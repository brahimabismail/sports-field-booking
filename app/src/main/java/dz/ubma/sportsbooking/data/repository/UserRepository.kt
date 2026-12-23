package dz.ubma.sportsbooking.data.repository

import com.google.firebase.firestore.FirebaseFirestore
import dz.ubma.sportsbooking.data.model.UserRole

class UserRepository(
    private val firestore: FirebaseFirestore
) {

    /** Reads the role of a user. A missing profile or role counts as a normal user. */
    fun getRole(
        userId: String,
        onResult: (String?, Exception?) -> Unit
    ) {
        firestore.collection("users")
            .document(userId)
            .get()
            .addOnSuccessListener { document ->
                onResult(document.getString("role") ?: UserRole.USER, null)
            }
            .addOnFailureListener { exception ->
                onResult(null, exception)
            }
    }

    fun getFullName(
        userId: String,
        onResult: (String?, Exception?) -> Unit
    ) {
        firestore.collection("users")
            .document(userId)
            .get()
            .addOnSuccessListener { document ->
                onResult(document.getString("fullName"), null)
            }
            .addOnFailureListener { exception ->
                onResult(null, exception)
            }
    }
}
