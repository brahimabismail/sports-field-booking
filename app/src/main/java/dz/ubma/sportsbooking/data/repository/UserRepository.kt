package dz.ubma.sportsbooking.data.repository

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import dz.ubma.sportsbooking.data.model.UserProfile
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

    /** Realtime personal information of a user. */
    fun listenToProfile(
        userId: String,
        onResult: (UserProfile?, Exception?) -> Unit
    ): ListenerRegistration {

        return firestore.collection("users")
            .document(userId)
            .addSnapshotListener { document, error ->

                if (error != null || document == null) {
                    onResult(null, error)
                    return@addSnapshotListener
                }

                onResult(
                    UserProfile(
                        fullName = document.getString("fullName").orEmpty(),
                        email = document.getString("email").orEmpty(),
                        phone = document.getString("phone").orEmpty(),
                        role = document.getString("role") ?: UserRole.USER
                    ),
                    null
                )
            }
    }

    /** The name and the phone are the only values a user may change (see firestore.rules). */
    fun updateProfile(
        userId: String,
        fullName: String,
        phone: String,
        onResult: (Exception?) -> Unit
    ) {
        val changes = mapOf<String, Any>(
            "fullName" to fullName,
            "phone" to phone
        )

        firestore.collection("users")
            .document(userId)
            .update(changes)
            .addOnSuccessListener { onResult(null) }
            .addOnFailureListener { exception -> onResult(exception) }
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
