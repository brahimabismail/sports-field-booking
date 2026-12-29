package dz.ubma.sportsbooking.ui.owner

import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import dz.ubma.sportsbooking.data.model.Field
import dz.ubma.sportsbooking.data.repository.FieldRepository

/** Saves the Add Field and Edit Field forms. */
class FieldFormViewModel(
    private val repository: FieldRepository
) : ViewModel() {

    private val _isSaving = MutableLiveData<Boolean>()
    val isSaving: LiveData<Boolean> = _isSaving

    // true once the field was saved
    private val _saved = MutableLiveData<Boolean>()
    val saved: LiveData<Boolean> = _saved

    private val _error = MutableLiveData<String?>()
    val error: LiveData<String?> = _error

    /** Creates the field, or updates it if there is an [original]. */
    fun save(field: Field, original: Field?) {
        if (_isSaving.value == true) return

        _isSaving.value = true

        if (original == null) {
            repository.addField(field) { _, error -> onSaved(error) }
        } else {
            repository.updateField(field, original) { error -> onSaved(error) }
        }
    }

    /** Called after the message was displayed, so it is not shown twice. */
    fun errorShown() {
        _error.value = null
    }

    private fun onSaved(error: Exception?) {
        _isSaving.value = false

        if (error != null) {
            Log.e("FIELD_FORM", "Saving the field failed", error)
            _error.value = "Could not save the field. Please try again."
        } else {
            _saved.value = true
        }
    }
}

class FieldFormViewModelFactory(
    private val repository: FieldRepository
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(FieldFormViewModel::class.java)) {
            return FieldFormViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
