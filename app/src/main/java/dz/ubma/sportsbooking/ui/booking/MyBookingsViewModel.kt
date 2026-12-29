package dz.ubma.sportsbooking.ui.booking

import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.google.firebase.firestore.ListenerRegistration
import dz.ubma.sportsbooking.data.model.Booking
import dz.ubma.sportsbooking.data.model.canBeCancelled
import dz.ubma.sportsbooking.data.model.isUpcoming
import dz.ubma.sportsbooking.data.repository.BookingRepository
import dz.ubma.sportsbooking.data.repository.ReviewRepository

class MyBookingsViewModel(
    private val repository: BookingRepository,
    private val reviewRepository: ReviewRepository,
    private val userId: String
) : ViewModel() {

    // The bookings of the selected tab
    private val _bookings = MutableLiveData<List<Booking>>()
    val bookings: LiveData<List<Booking>> = _bookings

    // true = "Upcoming" tab, false = "Past / Closed" tab
    private val _showUpcoming = MutableLiveData(true)
    val showUpcoming: LiveData<Boolean> = _showUpcoming

    private val _message = MutableLiveData<String?>()
    val message: LiveData<String?> = _message

    // The owner's number, for the accepted bookings
    private val contactPhones = ContactPhones(repository) { it.ownerId }
    val phones: LiveData<Map<String, String>> = contactPhones.phones

    private var allBookings: List<Booking>? = null
    private var listener: ListenerRegistration? = null
    private var isBusy = false

    fun startListening() {
        stopListening()

        listener = repository.listenToUserBookings(userId) { bookings, error ->
            if (error != null) {
                Log.e(TAG, "Loading the bookings failed", error)
                _message.value = "Could not load your bookings."
            } else {
                allBookings = bookings.orEmpty()
                contactPhones.load(bookings.orEmpty())
                showTab()
            }
        }
    }

    fun stopListening() {
        listener?.remove()
        listener = null
    }

    fun selectTab(upcoming: Boolean) {
        _showUpcoming.value = upcoming
        showTab()
    }

    fun cancel(booking: Booking) {
        if (isBusy) return

        // The list may have been open for a long time
        if (!booking.canBeCancelled()) {
            _message.value = "This booking has already started."
            return
        }

        isBusy = true
        repository.cancelBooking(booking.id) { cancelled, error ->
            isBusy = false

            if (error != null) Log.e(TAG, "Cancelling the booking failed", error)

            _message.value = when (cancelled) {
                true -> "Booking cancelled"
                false -> "This booking is already closed."
                null -> "Could not cancel the booking. Please try again."
            }
        }
    }

    fun rate(booking: Booking, rating: Int, comment: String) {
        if (isBusy) return

        isBusy = true
        reviewRepository.addReview(booking, rating, comment) { saved, error ->
            isBusy = false

            if (error != null) Log.e(TAG, "Saving the review failed", error)

            _message.value = when (saved) {
                true -> "Thank you for your review!"
                false -> "This booking can no longer be rated."
                null -> "Could not send the review. Please try again."
            }
        }
    }

    fun messageShown() {
        _message.value = null
    }

    private fun showTab() {
        val bookings = allBookings ?: return
        val sorted = bookings.sortedWith(compareBy({ it.bookingDate }, { it.startHour }))

        // Upcoming: the soonest first. Past: the newest first
        _bookings.value = if (_showUpcoming.value == true) {
            sorted.filter { it.isUpcoming() }
        } else {
            sorted.filterNot { it.isUpcoming() }.reversed()
        }
    }

    override fun onCleared() {
        stopListening()
        super.onCleared()
    }

    companion object {
        private const val TAG = "MY_BOOKINGS"
    }
}

class MyBookingsViewModelFactory(
    private val repository: BookingRepository,
    private val reviewRepository: ReviewRepository,
    private val userId: String
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(MyBookingsViewModel::class.java)) {
            return MyBookingsViewModel(repository, reviewRepository, userId) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
