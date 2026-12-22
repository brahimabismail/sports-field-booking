package dz.ubma.sportsbooking.ui.owner

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.google.firebase.firestore.ListenerRegistration
import dz.ubma.sportsbooking.data.model.Field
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

    private val _error = MutableLiveData<String?>()
    val error: LiveData<String?> = _error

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

        bookingsListener = bookingRepository.listenToOwnerBookings(ownerId) { bookings, error ->
            _bookingsCount.value = if (error != null) null else bookings?.size ?: 0
        }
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
