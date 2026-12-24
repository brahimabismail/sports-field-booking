package dz.ubma.sportsbooking.ui.owner

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.google.firebase.firestore.ListenerRegistration
import dz.ubma.sportsbooking.data.model.Booking
import dz.ubma.sportsbooking.data.model.BookingStatus
import dz.ubma.sportsbooking.data.model.Field
import dz.ubma.sportsbooking.data.model.OwnerStats
import dz.ubma.sportsbooking.data.model.isUpcoming
import dz.ubma.sportsbooking.data.model.shownStatus
import dz.ubma.sportsbooking.data.repository.BookingRepository
import dz.ubma.sportsbooking.data.repository.FieldRepository

class OwnerDashboardViewModel(
    private val fieldRepository: FieldRepository,
    private val bookingRepository: BookingRepository,
    private val ownerId: String
) : ViewModel() {

    private val _fields = MutableLiveData<List<Field>>()
    val fields: LiveData<List<Field>> = _fields

    // null = the number could not be loaded
    private val _bookingsCount = MutableLiveData<Int?>()
    val bookingsCount: LiveData<Int?> = _bookingsCount

    // null = the numbers could not be loaded
    private val _stats = MutableLiveData<OwnerStats?>()
    val stats: LiveData<OwnerStats?> = _stats

    private val _pendingCount = MutableLiveData<Int>()
    val pendingCount: LiveData<Int> = _pendingCount

    private val _error = MutableLiveData<String?>()
    val error: LiveData<String?> = _error

    // Result of the last delete, shown once
    private val _message = MutableLiveData<String?>()
    val message: LiveData<String?> = _message

    // null = not loaded yet
    private var bookings: List<Booking>? = null

    private var fieldsListener: ListenerRegistration? = null
    private var bookingsListener: ListenerRegistration? = null

    fun startListening() {
        stopListening()

        fieldsListener = fieldRepository.listenToOwnerFields(ownerId) { fields, error ->
            if (error != null) {
                _error.value = "Could not load your fields."
            } else {
                _error.value = null
                _fields.value = fields ?: emptyList()
            }
        }

        bookingsListener = bookingRepository.listenToOwnerBookings(ownerId) { result, error ->
            bookings = if (error != null) null else result.orEmpty()
            _bookingsCount.value = bookings?.size
            _stats.value = bookings?.let { OwnerStats.of(it) }
            _pendingCount.value =
                bookings.orEmpty().count { it.shownStatus == BookingStatus.PENDING }
        }
    }

    /** Customers must not keep a booking for a field that no longer exists. */
    fun canDelete(field: Field): Boolean {
        val bookings = bookings

        if (bookings == null) {
            _message.value = "Loading the bookings, try again in a moment."
            return false
        }
        if (bookings.any { it.fieldId == field.id && it.isUpcoming() }) {
            _message.value = "This field has upcoming bookings or requests. " +
                    "Reject the requests, or wait until the bookings are finished."
            return false
        }
        return true
    }

    // The realtime listener removes the field from the list by itself
    fun deleteField(field: Field) {
        // A request may have arrived while the confirmation was open
        if (!canDelete(field)) return

        fieldRepository.deleteField(field.id) { error ->
            _message.value = if (error != null) {
                "Could not delete the field. Please try again."
            } else {
                "Field deleted"
            }
        }
    }

    fun messageShown() {
        _message.value = null
    }

    fun stopListening() {
        fieldsListener?.remove()
        fieldsListener = null
        bookingsListener?.remove()
        bookingsListener = null
    }

    override fun onCleared() {
        stopListening()
        super.onCleared()
    }
}

class OwnerDashboardViewModelFactory(
    private val fieldRepository: FieldRepository,
    private val bookingRepository: BookingRepository,
    private val ownerId: String
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(OwnerDashboardViewModel::class.java)) {
            return OwnerDashboardViewModel(fieldRepository, bookingRepository, ownerId) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
