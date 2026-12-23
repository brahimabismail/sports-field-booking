package dz.ubma.sportsbooking.data.repository

import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import dz.ubma.sportsbooking.data.model.Booking
import dz.ubma.sportsbooking.data.model.BookingStatus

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
