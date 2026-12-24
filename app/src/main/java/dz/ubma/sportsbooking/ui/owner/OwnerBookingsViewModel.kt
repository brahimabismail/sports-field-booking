package dz.ubma.sportsbooking.ui.owner

import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.google.firebase.firestore.ListenerRegistration
import dz.ubma.sportsbooking.data.model.Booking
import dz.ubma.sportsbooking.data.model.BookingStatus
import dz.ubma.sportsbooking.data.model.canBeCancelled
import dz.ubma.sportsbooking.data.model.hasStarted
import dz.ubma.sportsbooking.data.model.overlaps
import dz.ubma.sportsbooking.data.model.shownStatus
import dz.ubma.sportsbooking.data.repository.AcceptResult
import dz.ubma.sportsbooking.data.repository.BookingRepository
import dz.ubma.sportsbooking.data.repository.UserRepository
import dz.ubma.sportsbooking.ui.booking.ContactPhones

class OwnerBookingsViewModel(
    private val repository: BookingRepository,
    private val userRepository: UserRepository,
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

    // The customer's number, for the accepted bookings
    private val contactPhones = ContactPhones(repository) { it.userId }
    val phones: LiveData<Map<String, String>> = contactPhones.phones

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
                contactPhones.load(bookings.orEmpty())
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

        if (booking.hasStarted()) {
            _message.value = "This time has already passed."
            return
        }

        isBusy = true

        // The customer will see this number once the booking is accepted
        userRepository.getProfile(ownerId) { profile, error ->
            if (profile == null) {
                isBusy = false
                Log.e(TAG, "Loading the owner profile failed", error)
                _message.value = "Could not accept the booking. Please try again."
            } else {
                accept(booking, profile.phone)
            }
        }
    }

    private fun accept(booking: Booking, ownerPhone: String) {
        repository.acceptBooking(booking.id, ownerPhone) { result, error ->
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

    fun reject(booking: Booking, reason: String) {
        if (isBusy) return

        isBusy = true
        repository.rejectBooking(booking.id, reason) { error ->
            isBusy = false

            if (error != null) Log.e(TAG, "Rejecting the booking failed", error)

            _message.value = if (error == null) {
                "Booking rejected"
            } else {
                "Could not reject the booking. Please try again."
            }
        }
    }

    /** Cancels an accepted booking, for example because of the weather. */
    fun cancel(booking: Booking, reason: String) {
        if (isBusy) return

        if (!booking.canBeCancelled()) {
            _message.value = "This booking has already started."
            return
        }

        isBusy = true
        repository.cancelBooking(booking.id, reason) { cancelled, error ->
            isBusy = false

            if (error != null) Log.e(TAG, "Cancelling the booking failed", error)

            _message.value = when (cancelled) {
                true -> "Booking cancelled"
                false -> "This booking is already closed."
                null -> "Could not cancel the booking. Please try again."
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
            .filter { it.overlaps(accepted) }
            .forEach { other ->
                repository.rejectBooking(other.id, HOURS_TAKEN_REASON) { error ->
                    // Not serious: the request stays pending and cannot be accepted
                    if (error != null) Log.e(TAG, "Automatic rejection failed", error)
                }
            }
    }

    private fun showFiltered() {
        val status = _filter.value
        val bookings = _allBookings.value ?: return

        // Requests to answer first (the soonest at the top), then the others (newest first)
        val (pending, others) = bookings
            .filter { status == null || it.shownStatus == status }
            .sortedWith(compareBy({ it.bookingDate }, { it.startHour }))
            .partition { it.shownStatus == BookingStatus.PENDING }

        _shownBookings.value = pending + others.reversed()
    }

    override fun onCleared() {
        stopListening()
        super.onCleared()
    }

    companion object {
        private const val TAG = "OWNER_BOOKINGS"
        private const val HOURS_TAKEN_REASON = "These hours were booked by another customer."
    }
}

class OwnerBookingsViewModelFactory(
    private val repository: BookingRepository,
    private val userRepository: UserRepository,
    private val ownerId: String
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(OwnerBookingsViewModel::class.java)) {
            return OwnerBookingsViewModel(repository, userRepository, ownerId) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
