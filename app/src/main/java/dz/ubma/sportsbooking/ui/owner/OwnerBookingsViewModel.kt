package dz.ubma.sportsbooking.ui.owner

import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.google.firebase.firestore.ListenerRegistration
import dz.ubma.sportsbooking.data.model.Booking
import dz.ubma.sportsbooking.data.model.BookingStatus
import dz.ubma.sportsbooking.data.repository.AcceptResult
import dz.ubma.sportsbooking.data.repository.BookingRepository
import java.time.LocalDate
import java.time.LocalTime

class OwnerBookingsViewModel(
    private val repository: BookingRepository,
    private val ownerId: String
) : ViewModel() {

    // Every booking of the owner, used for the counters
    private val _allBookings = MutableLiveData<List<Booking>>()
    val allBookings: LiveData<List<Booking>> = _allBookings

    // The bookings of the selected tab
    private val _shownBookings = MutableLiveData<List<Booking>>()
    val shownBookings: LiveData<List<Booking>> = _shownBookings

    // null = the "All" tab
    private val _filter = MutableLiveData<String?>()
    val filter: LiveData<String?> = _filter

    private val _message = MutableLiveData<String?>()
    val message: LiveData<String?> = _message

    private var listener: ListenerRegistration? = null

    // An answer is being saved: ignore other clicks until it is finished
    private var isBusy = false

    fun startListening() {
        stopListening()

        listener = repository.listenToOwnerBookings(ownerId) { bookings, error ->
            if (error != null) {
                Log.e(TAG, "Loading the bookings failed", error)
                _message.value = "Could not load the bookings."
            } else {
                _allBookings.value = bookings.orEmpty()
                showFiltered()
            }
        }
    }

    fun stopListening() {
        listener?.remove()
        listener = null
    }

    fun selectFilter(status: String?) {
        _filter.value = status
        showFiltered()
    }

    fun accept(booking: Booking) {
        if (isBusy) return

        if (hasStarted(booking)) {
            _message.value = "This time has already passed. You can only reject the request."
            return
        }

        isBusy = true
        repository.acceptBooking(booking.id) { result, error ->
            isBusy = false

            if (error != null) Log.e(TAG, "Accepting the booking failed", error)

            _message.value = when (result) {
                AcceptResult.ACCEPTED -> {
                    rejectOverlapping(booking)
                    "Booking accepted"
                }
                AcceptResult.HOURS_TAKEN -> "These hours are already booked. Reject this request."
                AcceptResult.NOT_PENDING -> "This request was already answered or cancelled."
                null -> "Could not accept the booking. Please try again."
            }
        }
    }

    fun reject(booking: Booking) {
        if (isBusy) return

        isBusy = true
        repository.rejectBooking(booking.id) { error ->
            isBusy = false

            if (error != null) Log.e(TAG, "Rejecting the booking failed", error)

            _message.value = if (error == null) {
                "Booking rejected"
            } else {
                "Could not reject the booking. Please try again."
            }
        }
    }

    fun messageShown() {
        _message.value = null
    }

    /** The other requests for the same hours can no longer be accepted. */
    private fun rejectOverlapping(accepted: Booking) {
        _allBookings.value.orEmpty()
            .filter { it.id != accepted.id && it.status == BookingStatus.PENDING }
            .filter { overlap(it, accepted) }
            .forEach { other ->
                repository.rejectBooking(other.id) { error ->
                    // Not serious: the request stays pending and cannot be accepted
                    if (error != null) Log.e(TAG, "Automatic rejection failed", error)
                }
            }
    }

    private fun overlap(a: Booking, b: Booking): Boolean {
        return a.fieldId == b.fieldId &&
                a.bookingDate == b.bookingDate &&
                a.startHour < b.startHour + b.durationHours &&
                b.startHour < a.startHour + a.durationHours
    }

    private fun hasStarted(booking: Booking): Boolean {
        // Dates like 2026-12-25 sort correctly as text
        val today = LocalDate.now().toString()

        return booking.bookingDate < today ||
                (booking.bookingDate == today && booking.startHour <= LocalTime.now().hour)
    }

    private fun showFiltered() {
        val status = _filter.value
        val bookings = _allBookings.value ?: return

        // Requests to answer first (the soonest at the top), then the others (newest first)
        val (pending, others) = bookings
            .filter { status == null || it.status == status }
            .sortedWith(compareBy({ it.bookingDate }, { it.startHour }))
            .partition { it.status == BookingStatus.PENDING }

        _shownBookings.value = pending + others.reversed()
    }

    override fun onCleared() {
        stopListening()
        super.onCleared()
    }

    companion object {
        private const val TAG = "OWNER_BOOKINGS"
    }
}

class OwnerBookingsViewModelFactory(
    private val repository: BookingRepository,
    private val ownerId: String
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(OwnerBookingsViewModel::class.java)) {
            return OwnerBookingsViewModel(repository, ownerId) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
