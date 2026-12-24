package dz.ubma.sportsbooking.data.repository

import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import dz.ubma.sportsbooking.data.model.Booking
import dz.ubma.sportsbooking.data.model.BookingStatus

/** Result of an attempt to accept a booking. */
enum class AcceptResult {
    ACCEPTED,
    HOURS_TAKEN,
    NOT_PENDING
}

class BookingRepository(
    private val firestore: FirebaseFirestore
) {

    private val bookingsCollection =
        firestore.collection("bookings")

    // 1. Create a new booking request
    fun createBooking(
        booking: Booking,
        onResult: (String?, Exception?) -> Unit
    ) {

        // Validate required information
        if (
            booking.fieldId.isBlank() ||
            booking.userId.isBlank() ||
            booking.ownerId.isBlank() ||
            booking.bookingDate.isBlank() ||
            booking.startTime.isBlank() ||
            booking.endTime.isBlank()
        ) {
            onResult(null, IllegalArgumentException(
                "All booking information is required."
            ))
            return
        }

        // Validate date and time formats
        val datePattern = Regex("""\d{4}-\d{2}-\d{2}""")
        // 24:00 = a booking that ends at midnight
        val timePattern = Regex("""(([01]\d|2[0-3]):[0-5]\d)|24:00""")

        if (!datePattern.matches(booking.bookingDate)) {
            onResult(null, IllegalArgumentException(
                "Invalid date format. Use yyyy-MM-dd."
            ))
            return
        }

        if (
            !timePattern.matches(booking.startTime) ||
            !timePattern.matches(booking.endTime) ||
            booking.startTime >= booking.endTime
        ) {
            onResult(null, IllegalArgumentException(
                "Invalid booking time."
            ))
            return
        }

        // Generate a unique booking document
        val bookingRef = bookingsCollection.document()

        // The keys and values are checked by firestore.rules
        val newBooking = hashMapOf<String, Any>(
            "fieldId" to booking.fieldId,
            "fieldName" to booking.fieldName,
            "fieldLocation" to booking.fieldLocation,
            "fieldImageUrl" to booking.fieldImageUrl,
            "userId" to booking.userId,
            "ownerId" to booking.ownerId,
            "customerName" to booking.customerName,
            "customerEmail" to booking.customerEmail,
            "bookingDate" to booking.bookingDate,
            "startTime" to booking.startTime,
            "endTime" to booking.endTime,
            "startHour" to booking.startHour,
            "durationHours" to booking.durationHours,
            "totalPrice" to booking.totalPrice,
            "status" to BookingStatus.PENDING,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )

        // Save request in Firestore
        bookingRef.set(newBooking)
            .addOnSuccessListener {
                onResult(bookingRef.id, null)
            }
            .addOnFailureListener { exception ->
                onResult(null, exception)
            }
    }

    // 2. Listen to a user's bookings
    fun listenToUserBookings(
        userId: String,
        onResult: (List<Booking>?, Exception?) -> Unit
    ): ListenerRegistration {

        return bookingsCollection
            .whereEqualTo("userId", userId)
            .addSnapshotListener { snapshot, error ->

                if (error != null) {
                    onResult(null, error)
                    return@addSnapshotListener
                }

                val bookings = snapshot
                    ?.toObjects(Booking::class.java)
                    .orEmpty()

                onResult(bookings, null)
            }
    }

    /** Reads once the bookings of a customer for one field. */
    fun getUserBookings(
        userId: String,
        fieldId: String,
        onResult: (List<Booking>?, Exception?) -> Unit
    ) {
        bookingsCollection
            .whereEqualTo("userId", userId)
            .whereEqualTo("fieldId", fieldId)
            .get()
            .addOnSuccessListener { result ->
                onResult(result.toObjects(Booking::class.java), null)
            }
            .addOnFailureListener { exception -> onResult(null, exception) }
    }

    /**
     * Hours of one day that are already booked (accepted by the owner).
     * Each one is a document in "bookingSlots", without any customer information.
     */
    fun listenToTakenHours(
        fieldId: String,
        bookingDate: String,
        onResult: (Set<Int>?, Exception?) -> Unit
    ): ListenerRegistration {

        return firestore.collection("bookingSlots")
            .whereEqualTo("fieldId", fieldId)
            .whereEqualTo("bookingDate", bookingDate)
            .addSnapshotListener { snapshot, error ->

                if (error != null) {
                    onResult(null, error)
                    return@addSnapshotListener
                }

                val hours = snapshot?.documents.orEmpty()
                    .mapNotNull { it.getLong("hour")?.toInt() }
                    .toSet()

                onResult(hours, null)
            }
    }

    /**
     * Accepts a pending request and books its hours, all or nothing.
     * Each booked hour is one document in "bookingSlots" whose id contains the field,
     * the date and the hour, so the same hour can never be booked twice.
     */
    fun acceptBooking(
        bookingId: String,
        onResult: (AcceptResult?, Exception?) -> Unit
    ) {
        val bookingRef = bookingsCollection.document(bookingId)

        firestore.runTransaction<AcceptResult> { transaction ->

            // A transaction must do all its reads before its writes
            val booking = transaction.get(bookingRef).toObject(Booking::class.java)

            if (booking == null || booking.status != BookingStatus.PENDING) {
                return@runTransaction AcceptResult.NOT_PENDING
            }

            val slots = slotsOf(booking)

            if (slots.values.any { transaction.get(it).exists() }) {
                return@runTransaction AcceptResult.HOURS_TAKEN
            }

            transaction.update(bookingRef, statusChange(BookingStatus.CONFIRMED))

            slots.forEach { (hour, slotRef) ->
                transaction.set(
                    slotRef,
                    hashMapOf<String, Any>(
                        "bookingId" to bookingId,
                        "fieldId" to booking.fieldId,
                        "bookingDate" to booking.bookingDate,
                        "hour" to hour
                    )
                )
            }

            AcceptResult.ACCEPTED
        }
            .addOnSuccessListener { result -> onResult(result, null) }
            .addOnFailureListener { exception -> onResult(null, exception) }
    }

    fun rejectBooking(
        bookingId: String,
        onResult: (Exception?) -> Unit
    ) {
        bookingsCollection.document(bookingId)
            .update(statusChange(BookingStatus.REJECTED))
            .addOnSuccessListener { onResult(null) }
            .addOnFailureListener { exception -> onResult(exception) }
    }

    /**
     * The customer cancels a request or an accepted booking.
     * The hours of an accepted booking become free again in the same operation.
     * Result: true = cancelled, false = it was already closed, null = error.
     */
    fun cancelBooking(
        bookingId: String,
        onResult: (Boolean?, Exception?) -> Unit
    ) {
        val bookingRef = bookingsCollection.document(bookingId)

        firestore.runTransaction<Boolean> { transaction ->

            val booking = transaction.get(bookingRef).toObject(Booking::class.java)
            val wasConfirmed = booking?.status == BookingStatus.CONFIRMED

            if (booking == null || (booking.status != BookingStatus.PENDING && !wasConfirmed)) {
                return@runTransaction false
            }

            transaction.update(bookingRef, statusChange(BookingStatus.CANCELLED))

            if (wasConfirmed) {
                slotsOf(booking).values.forEach { transaction.delete(it) }
            }

            true
        }
            .addOnSuccessListener { cancelled -> onResult(cancelled, null) }
            .addOnFailureListener { exception -> onResult(null, exception) }
    }

    /** Hour -> document that represents this hour in "bookingSlots". */
    private fun slotsOf(booking: Booking): Map<Long, DocumentReference> {
        val hours = booking.startHour until booking.startHour + booking.durationHours

        return hours.associateWith { hour ->
            firestore.collection("bookingSlots")
                .document("${booking.fieldId}_${booking.bookingDate}_$hour")
        }
    }

    private fun statusChange(status: String): Map<String, Any> = mapOf(
        "status" to status,
        "updatedAt" to FieldValue.serverTimestamp()
    )

    /** Every booking of the platform (admin). */
    fun listenToAllBookings(
        onResult: (List<Booking>?, Exception?) -> Unit
    ): ListenerRegistration {

        return bookingsCollection.addSnapshotListener { snapshot, error ->

            if (error != null) {
                onResult(null, error)
                return@addSnapshotListener
            }

            onResult(snapshot?.toObjects(Booking::class.java).orEmpty(), null)
        }
    }

    // 3. Listen to an owner's booking requests
    fun listenToOwnerBookings(
        ownerId: String,
        onResult: (List<Booking>?, Exception?) -> Unit
    ): ListenerRegistration {

        return bookingsCollection
            .whereEqualTo("ownerId", ownerId)
            .addSnapshotListener { snapshot, error ->

                if (error != null) {
                    onResult(null, error)
                    return@addSnapshotListener
                }

                val bookings = snapshot
                    ?.toObjects(Booking::class.java)
                    .orEmpty()

                onResult(bookings, null)
            }
    }
}
