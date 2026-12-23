package dz.ubma.sportsbooking.data.repository

import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import dz.ubma.sportsbooking.data.model.UserProfile
import dz.ubma.sportsbooking.data.model.UserRole
import dz.ubma.sportsbooking.data.model.UserStatus

class UserRepository(
    private val firestore: FirebaseFirestore
) {

    /** Reads a profile once. Without a document, the user counts as a normal user. */
    fun getProfile(
        userId: String,
        onResult: (UserProfile?, Exception?) -> Unit
    ) {
        firestore.collection("users")
            .document(userId)
            .get()
            .addOnSuccessListener { document -> onResult(toProfile(document), null) }
            .addOnFailureListener { exception -> onResult(null, exception) }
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

                onResult(toProfile(document), null)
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

    /** Every account, sorted by name (admin). */
    fun listenToUsers(
        onResult: (List<UserProfile>?, Exception?) -> Unit
    ): ListenerRegistration {

        return firestore.collection("users")
            .addSnapshotListener { snapshot, error ->

                if (error != null) {
                    onResult(null, error)
                    return@addSnapshotListener
                }

                val users = snapshot?.documents.orEmpty()
                    .map { toProfile(it) }
                    .sortedBy { it.fullName.lowercase() }

                onResult(users, null)
            }
    }

    /**
     * Admin only: blocks or unblocks a user.
     * The fields of an owner are hidden or shown again in the same operation.
     */
    fun setBlocked(
        userId: String,
        blocked: Boolean,
        onResult: (Exception?) -> Unit
    ) {
        val status = if (blocked) UserStatus.BLOCKED else UserStatus.ACTIVE

        firestore.collection("fields")
            .whereEqualTo("ownerId", userId)
            .get()
            .addOnSuccessListener { fields ->
                val batch = firestore.batch()

                batch.update(
                    firestore.collection("users").document(userId),
                    mapOf<String, Any>("status" to status)
                )
                fields.documents.forEach { field ->
                    batch.update(field.reference, mapOf<String, Any>("ownerBlocked" to blocked))
                }

                batch.commit()
                    .addOnSuccessListener { onResult(null) }
                    .addOnFailureListener { exception -> onResult(exception) }
            }
            .addOnFailureListener { exception -> onResult(exception) }
    }

    private fun toProfile(document: DocumentSnapshot) = UserProfile(
        id = document.id,
        fullName = document.getString("fullName").orEmpty(),
        email = document.getString("email").orEmpty(),
        phone = document.getString("phone").orEmpty(),
        role = document.getString("role") ?: UserRole.USER,
        status = document.getString("status") ?: UserStatus.ACTIVE
    )
}
