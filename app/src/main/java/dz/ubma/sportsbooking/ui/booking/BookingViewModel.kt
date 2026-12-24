package dz.ubma.sportsbooking.ui.booking

import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.google.firebase.firestore.ListenerRegistration
import dz.ubma.sportsbooking.BookingFormat
import dz.ubma.sportsbooking.data.model.Booking
import dz.ubma.sportsbooking.data.model.BookingRules
import dz.ubma.sportsbooking.data.model.Field
import dz.ubma.sportsbooking.data.model.UserProfile
import dz.ubma.sportsbooking.data.model.isUpcoming
import dz.ubma.sportsbooking.data.model.overlaps
import dz.ubma.sportsbooking.data.repository.BookingRepository
import dz.ubma.sportsbooking.data.repository.UserRepository
import java.time.LocalDate
import java.time.LocalTime

/** What the user has chosen so far on the booking screen. */
data class BookingSelection(
    val date: LocalDate? = null,
    val startHour: Int? = null,
    val duration: Int? = null
)

class BookingViewModel(
    private val bookingRepository: BookingRepository,
    private val userRepository: UserRepository,
    private val field: Field,
    private val userId: String,
    private val userEmail: String
) : ViewModel() {

    private val _selection = MutableLiveData<BookingSelection>()
    val selection: LiveData<BookingSelection> = _selection

    private val _isSending = MutableLiveData<Boolean>()
    val isSending: LiveData<Boolean> = _isSending

    private val _message = MutableLiveData<String?>()
    val message: LiveData<String?> = _message

    // The booking, once it was saved
    private val _created = MutableLiveData<Booking?>()
    val created: LiveData<Booking?> = _created

    private var current = BookingSelection()

    // Hours already booked on the selected day. null = not loaded yet
    private var takenHours: Set<Int>? = null
    private var slotsListener: ListenerRegistration? = null

    fun selectDate(date: LocalDate) {
        update(BookingSelection(date = date))
        takenHours = null
        slotsListener?.remove()

        slotsListener = bookingRepository.listenToTakenHours(
            field.id,
            date.toString()
        ) { hours, error ->
            if (error != null) {
                Log.e(TAG, "Loading the booked hours failed", error)
                takenHours = null
                _message.value = "Could not load the available hours."
            } else {
                takenHours = hours.orEmpty()
                dropSelectionIfTaken()
            }
        }
    }

    fun selectStart(hour: Int) {
        update(current.copy(startHour = hour, duration = 1))
    }

    fun selectDuration(hours: Int) {
        update(current.copy(duration = hours))
    }

    /** Free start hours of the selected day, or null while they are loading. */
    fun freeStartHours(): List<Int>? {
        val date = current.date ?: return null
        val taken = takenHours ?: return null

        // Today, only the hours that have not started yet
        val firstHour = if (date == LocalDate.now()) LocalTime.now().hour + 1 else 0

        return BookingRules.freeStartHours(
            field.openHour.toInt(),
            field.closeHour.toInt(),
            taken,
            firstHour
        )
    }

    /** Durations that fit before the next booked hour and before closing. */
    fun possibleDurations(): List<Int> {
        val start = current.startHour ?: return emptyList()
        val taken = takenHours ?: return emptyList()

        return BookingRules.possibleDurations(start, field.closeHour.toInt(), taken)
    }

    fun send() {
        if (_isSending.value == true) return

        val date = current.date
        val start = current.startHour
        val duration = current.duration

        if (date == null || start == null || duration == null) {
            _message.value = "Choose a date and a time first."
            return
        }

        // The screen may have been open for a long time
        if (freeStartHours()?.contains(start) != true || duration !in possibleDurations()) {
            update(BookingSelection(date = date))
            _message.value = "This time is no longer available. Choose another one."
            return
        }

        _isSending.value = true

        val request = Booking(
            fieldId = field.id,
            bookingDate = date.toString(),
            startHour = start.toLong(),
            durationHours = duration.toLong()
        )

        bookingRepository.getUserBookings(userId, field.id) { bookings, error ->
            when {
                error != null -> {
                    Log.e(TAG, "Checking the previous requests failed", error)
                    onFailed()
                }
                bookings.orEmpty().any { it.isUpcoming() && it.overlaps(request) } -> {
                    _isSending.value = false
                    _message.value = "You already have a request or a booking for this time."
                }
                else -> loadProfileAndSave(date, start, duration)
            }
        }
    }

    private fun loadProfileAndSave(date: LocalDate, start: Int, duration: Int) {
        userRepository.getProfile(userId) { profile, error ->
            if (error != null || profile == null || profile.fullName.isBlank()) {
                Log.e(TAG, "Loading the customer profile failed", error)
                onFailed()
            } else {
                save(date, start, duration, profile)
            }
        }
    }

    fun messageShown() {
        _message.value = null
    }

    private fun save(date: LocalDate, start: Int, duration: Int, customer: UserProfile) {
        val booking = Booking(
            fieldId = field.id,
            fieldName = field.name,
            fieldLocation = field.location,
            fieldImageUrl = field.imageUrl,
            userId = userId,
            ownerId = field.ownerId,
            customerName = customer.fullName,
            customerEmail = userEmail,
            bookingDate = date.toString(),
            startTime = BookingFormat.hour(start),
            endTime = BookingFormat.hour(start + duration),
            startHour = start.toLong(),
            durationHours = duration.toLong(),
            totalPrice = field.price * duration
        )

        bookingRepository.createBooking(booking, customer.phone) { bookingId, error ->
            if (error != null || bookingId == null) {
                Log.e(TAG, "Saving the booking failed", error)
                onFailed()
            } else {
                _isSending.value = false
                _created.value = booking.copy(id = bookingId)
            }
        }
    }

    private fun onFailed() {
        _isSending.value = false
        _message.value = "Could not send the request. The field may have changed: " +
                "go back, refresh and try again."
    }

    private fun dropSelectionIfTaken() {
        val duration = current.duration ?: return
        val start = current.startHour ?: return
        val taken = takenHours ?: return

        if ((start until start + duration).any { it in taken }) {
            update(BookingSelection(date = current.date))
            _message.value = "This time was just booked. Choose another one."
        }
    }

    private fun update(selection: BookingSelection) {
        current = selection
        _selection.value = selection
    }

    override fun onCleared() {
        slotsListener?.remove()
        slotsListener = null
        super.onCleared()
    }

    companion object {
        private const val TAG = "BOOKING_FLOW"
    }
}

class BookingViewModelFactory(
    private val bookingRepository: BookingRepository,
    private val userRepository: UserRepository,
    private val field: Field,
    private val userId: String,
    private val userEmail: String
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(BookingViewModel::class.java)) {
            return BookingViewModel(
                bookingRepository, userRepository, field, userId, userEmail
            ) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
