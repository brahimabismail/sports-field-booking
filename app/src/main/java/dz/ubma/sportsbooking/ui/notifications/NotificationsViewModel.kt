package dz.ubma.sportsbooking.ui.notifications

import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.google.firebase.firestore.ListenerRegistration
import dz.ubma.sportsbooking.BookingFormat
import dz.ubma.sportsbooking.ReviewFormat
import dz.ubma.sportsbooking.data.model.AppNotification
import dz.ubma.sportsbooking.data.model.Booking
import dz.ubma.sportsbooking.data.model.BookingStatus
import dz.ubma.sportsbooking.data.model.Field
import dz.ubma.sportsbooking.data.model.FieldStatus
import dz.ubma.sportsbooking.data.model.NotificationTarget
import dz.ubma.sportsbooking.data.model.Review
import dz.ubma.sportsbooking.data.model.UserRole
import dz.ubma.sportsbooking.data.model.isCancelledByOwner
import dz.ubma.sportsbooking.data.model.ownerReason
import dz.ubma.sportsbooking.data.model.shownStatus
import dz.ubma.sportsbooking.data.repository.BookingRepository
import dz.ubma.sportsbooking.data.repository.FieldRepository
import dz.ubma.sportsbooking.data.repository.NotificationStore
import dz.ubma.sportsbooking.data.repository.ReviewRepository

/**
 * Builds the notifications from the bookings, the fields and the reviews: their status and
 * the time of its last change. Nothing else is stored in Firestore, so a notification
 * can never be missing, duplicated or sent by somebody else.
 *
 * [marksAsSeen] is true on the Notifications screen, false for the bell of the home pages.
 */
class NotificationsViewModel(
    private val bookingRepository: BookingRepository,
    private val fieldRepository: FieldRepository,
    private val reviewRepository: ReviewRepository,
    private val store: NotificationStore,
    private val userId: String,
    private val role: String,
    private val marksAsSeen: Boolean
) : ViewModel() {

    private val _notifications = MutableLiveData<List<AppNotification>>()
    val notifications: LiveData<List<AppNotification>> = _notifications

    private val _newCount = MutableLiveData<Int>()
    val newCount: LiveData<Int> = _newCount

    private var bookings: List<Booking> = emptyList()
    private var fields: List<Field> = emptyList()
    private var reviews: List<Review> = emptyList()

    // Collections that still have to answer once before anything is shown
    private var isBookingsLoaded = false
    private var isFieldsLoaded = false

    private var lastSeen = store.lastSeen(userId)
    private var listeners: List<ListenerRegistration> = emptyList()

    fun startListening() {
        stopListening()

        // On the Notifications screen the value stays the same, to keep the "new" marks
        if (!marksAsSeen) lastSeen = store.lastSeen(userId)

        listeners = when (role) {
            UserRole.ADMIN -> {
                isBookingsLoaded = true
                listOf(fieldRepository.listenToAllFields(::onFields))
            }
            UserRole.OWNER -> listOf(
                bookingRepository.listenToOwnerBookings(userId, ::onBookings),
                fieldRepository.listenToOwnerFields(userId, ::onFields),
                reviewRepository.listenToOwnerReviews(userId, ::onReviews)
            )
            else -> {
                isFieldsLoaded = true
                listOf(bookingRepository.listenToUserBookings(userId, ::onBookings))
            }
        }
    }

    fun stopListening() {
        listeners.forEach { it.remove() }
        listeners = emptyList()
    }

    private fun onBookings(result: List<Booking>?, error: Exception?) {
        if (error != null) {
            Log.e(TAG, "Loading the bookings failed", error)
            return
        }
        bookings = result.orEmpty()
        isBookingsLoaded = true
        show()
    }

    private fun onFields(result: List<Field>?, error: Exception?) {
        if (error != null) {
            Log.e(TAG, "Loading the fields failed", error)
            return
        }
        fields = result.orEmpty()
        isFieldsLoaded = true
        show()
    }

    private fun onReviews(result: List<Review>?, error: Exception?) {
        if (error != null) {
            Log.e(TAG, "Loading the reviews failed", error)
            return
        }
        reviews = result.orEmpty()
        show()
    }

    private fun show() {
        if (!isBookingsLoaded || !isFieldsLoaded) return

        val all = when (role) {
            UserRole.ADMIN -> fields.mapNotNull { adminNotification(it) }
            UserRole.OWNER -> bookings.mapNotNull { ownerNotification(it) } +
                    fields.mapNotNull { ownerNotification(it) } +
                    reviews.mapNotNull { ownerNotification(it) }
            else -> bookings.mapNotNull { customerNotification(it) }
        }

        // Without a time = still waiting for an answer: at the top
        val sorted = all
            .sortedByDescending { it.time ?: Long.MAX_VALUE }
            .take(MAX_NOTIFICATIONS)

        _notifications.value = sorted
        _newCount.value = sorted.count { it.isNew }

        if (marksAsSeen) {
            sorted.mapNotNull { it.time }.maxOrNull()?.let { store.saveLastSeen(userId, it) }
        }
    }

    private fun customerNotification(booking: Booking): AppNotification? {
        val title = when (booking.status) {
            BookingStatus.CONFIRMED -> "Booking accepted"
            BookingStatus.REJECTED -> "Booking rejected"
            BookingStatus.CANCELLED -> {
                // Not when the customer cancelled it
                if (!booking.isCancelledByOwner()) return null
                "Booking cancelled by the owner"
            }
            else -> return null
        }
        return bookingNotification(
            booking,
            title,
            if (booking.ownerReason.isBlank()) {
                booking.fieldName
            } else {
                "${booking.fieldName}\nReason: ${booking.ownerReason}"
            },
            NotificationTarget.MY_BOOKINGS
        )
    }

    private fun ownerNotification(booking: Booking): AppNotification? {
        val title = when (booking.shownStatus) {
            BookingStatus.PENDING -> "New booking request"
            BookingStatus.CANCELLED -> {
                if (booking.isCancelledByOwner()) return null
                "Booking cancelled by the customer"
            }
            else -> return null
        }
        return bookingNotification(
            booking,
            title,
            "${booking.customerName} - ${booking.fieldName}",
            NotificationTarget.OWNER_BOOKINGS
        )
    }

    private fun bookingNotification(
        booking: Booking,
        title: String,
        firstLine: String,
        target: NotificationTarget
    ): AppNotification? {
        // Empty only for an instant, while the server saves the change
        val time = booking.updatedAt?.toDate()?.time ?: return null

        return AppNotification(
            id = "${booking.id}_${booking.status}",
            title = title,
            text = "$firstLine\n${BookingFormat.dateTime(booking)}",
            time = time,
            isNew = time > lastSeen,
            target = target
        )
    }

    private fun ownerNotification(field: Field): AppNotification? {
        // Empty for the fields that an admin never approved or rejected
        val time = field.statusChangedAt?.toDate()?.time ?: return null

        val (title, text) = when (field.status) {
            FieldStatus.ACTIVE ->
                "Field approved" to "${field.name}\nCustomers can now see it."
            FieldStatus.REJECTED ->
                "Field rejected" to "${field.name}\nEdit it to send it for approval again."
            else -> return null
        }
        return AppNotification(
            id = "${field.id}_${field.status}",
            title = title,
            text = text,
            time = time,
            isNew = time > lastSeen,
            target = NotificationTarget.OWNER_FIELDS
        )
    }

    private fun ownerNotification(review: Review): AppNotification? {
        val time = review.createdAt?.toDate()?.time ?: return null

        val text = "${review.fieldName}  ${ReviewFormat.stars(review.rating)}"
        return AppNotification(
            id = "review_${review.id}",
            title = "New review from ${review.customerName}",
            text = if (review.comment.isBlank()) text else "$text\n${review.comment}",
            time = time,
            isNew = time > lastSeen,
            target = NotificationTarget.OWNER_FIELDS
        )
    }

    private fun adminNotification(field: Field): AppNotification? {
        if (field.status != FieldStatus.PENDING) return null

        return AppNotification(
            id = field.id,
            title = "Field waiting for approval",
            text = "${field.name}\n${field.location}",
            time = null,
            isNew = true,
            target = NotificationTarget.ADMIN_FIELDS
        )
    }

    override fun onCleared() {
        stopListening()
        super.onCleared()
    }

    companion object {
        private const val TAG = "NOTIFICATIONS"
        private const val MAX_NOTIFICATIONS = 50
    }
}

class NotificationsViewModelFactory(
    private val bookingRepository: BookingRepository,
    private val fieldRepository: FieldRepository,
    private val reviewRepository: ReviewRepository,
    private val store: NotificationStore,
    private val userId: String,
    private val role: String,
    private val marksAsSeen: Boolean
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(NotificationsViewModel::class.java)) {
            return NotificationsViewModel(
                bookingRepository, fieldRepository, reviewRepository, store, userId, role, marksAsSeen
            ) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
