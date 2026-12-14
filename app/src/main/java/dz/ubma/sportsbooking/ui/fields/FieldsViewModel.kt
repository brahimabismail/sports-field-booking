package dz.ubma.sportsbooking.ui.fields

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import dz.ubma.sportsbooking.data.model.Field
import dz.ubma.sportsbooking.data.repository.FieldRepository
import com.google.firebase.firestore.ListenerRegistration

class FieldsViewModel(
    private val repository: FieldRepository
) : ViewModel() {

    private val _fields = MutableLiveData<List<Field>>()
    val fields: LiveData<List<Field>> = _fields
    private val _isLoading = MutableLiveData<Boolean>()
    val isLoading: LiveData<Boolean> = _isLoading

    private val _error = MutableLiveData<String?>()
    val error: LiveData<String?> = _error
    private var listener: ListenerRegistration? = null
    fun startListening() {
        if (listener != null) return

        _isLoading.value = true
        _error.value = null

        listener = repository.listenToFields { fields, error ->

            _isLoading.value = false

            if (error != null) {
                _error.value = error.localizedMessage ?: "Unknown error"
                _fields.value = emptyList()

                listener?.remove()
                listener = null

                return@listenToFields
            }

            _fields.value = fields ?: emptyList()
        }
    }

    override fun onCleared() {
        super.onCleared()

        listener?.remove()
        listener = null
    }

}
