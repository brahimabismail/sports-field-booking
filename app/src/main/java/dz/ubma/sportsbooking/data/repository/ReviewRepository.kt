package dz.ubma.sportsbooking.data.repository

import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import dz.ubma.sportsbooking.ReviewFormat
import dz.ubma.sportsbooking.data.model.Booking
import dz.ubma.sportsbooking.data.model.Review

class ReviewRepository(
    private val firestore: FirebaseFirestore
) {

    private val reviews = firestore.collection("reviews")

    /**
     * Saves the review, marks the booking as reviewed and updates the average of the
     * field, all or nothing.
     * Result: true = saved, false = already reviewed or field deleted, null = error.
     */
    fun addReview(
        booking: Booking,
        rating: Int,
        comment: String,
        onResult: (Boolean?, Exception?) -> Unit
    ) {
        val bookingRef = firestore.collection("bookings").document(booking.id)
        val fieldRef = firestore.collection("fields").document(booking.fieldId)

        firestore.runTransaction<Boolean> { transaction ->

            // A transaction must do all its reads before its writes
            val saved = transaction.get(bookingRef).toObject(Booking::class.java)
            val field = transaction.get(fieldRef)

            if (saved == null || saved.reviewed || !field.exists()) {
                return@runTransaction false
            }

            transaction.set(
                reviews.document(booking.id),
                hashMapOf<String, Any>(
                    "fieldId" to saved.fieldId,
                    "fieldName" to saved.fieldName,
                    "ownerId" to saved.ownerId,
                    "customerName" to ReviewFormat.firstName(saved.customerName),
                    "rating" to rating.toLong(),
                    "comment" to comment,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            transaction.update(bookingRef, mapOf<String, Any>("reviewed" to true))
            transaction.update(
                fieldRef,
                mapOf<String, Any>(
                    "ratingSum" to (field.getLong("ratingSum") ?: 0L) + rating,
                    "ratingCount" to (field.getLong("ratingCount") ?: 0L) + 1,
                    "lastReviewId" to booking.id
                )
            )
            true
        }
            .addOnSuccessListener { result -> onResult(result, null) }
            .addOnFailureListener { exception -> onResult(null, exception) }
    }

    fun listenToFieldReviews(
        fieldId: String,
        onResult: (List<Review>?, Exception?) -> Unit
    ): ListenerRegistration = listen("fieldId", fieldId, onResult)

    fun listenToOwnerReviews(
        ownerId: String,
        onResult: (List<Review>?, Exception?) -> Unit
    ): ListenerRegistration = listen("ownerId", ownerId, onResult)

    /** Admin only: removes an offensive review and corrects the average of the field. */
    fun deleteReview(
        review: Review,
        onResult: (Exception?) -> Unit
    ) {
        val reviewRef = reviews.document(review.id)
        val fieldRef = firestore.collection("fields").document(review.fieldId)

        firestore.runTransaction<Boolean> { transaction ->
            val exists = transaction.get(reviewRef).exists()
            val field = transaction.get(fieldRef)

            if (exists) {
                transaction.delete(reviewRef)

                if (field.exists()) {
                    val sum = (field.getLong("ratingSum") ?: 0L) - review.rating
                    val count = (field.getLong("ratingCount") ?: 0L) - 1
                    transaction.update(
                        fieldRef,
                        mapOf<String, Any>(
                            "ratingSum" to maxOf(sum, 0L),
                            "ratingCount" to maxOf(count, 0L)
                        )
                    )
                }
            }
            exists
        }
            .addOnSuccessListener { onResult(null) }
            .addOnFailureListener { exception -> onResult(exception) }
    }

    private fun listen(
        key: String,
        value: String,
        onResult: (List<Review>?, Exception?) -> Unit
    ): ListenerRegistration {

        return reviews
            .whereEqualTo(key, value)
            .addSnapshotListener { snapshot, error ->

                if (error != null) {
                    onResult(null, error)
                    return@addSnapshotListener
                }

                // Newest first. Sorted here, so Firestore does not need a composite index
                val result = snapshot?.toObjects(Review::class.java).orEmpty()
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }

                onResult(result, null)
            }
    }
}
