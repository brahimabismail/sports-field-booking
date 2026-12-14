package dz.ubma.sportsbooking.ui.fields

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import dz.ubma.sportsbooking.data.repository.FieldRepository

class FieldsViewModelFactory(
    private val repository: FieldRepository
) : ViewModelProvider.Factory {

    override fun <T : ViewModel> create(modelClass: Class<T>): T {

        if (modelClass.isAssignableFrom(FieldsViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return FieldsViewModel(repository) as T
        }

        throw IllegalArgumentException("Unknown ViewModel class")
    }
}