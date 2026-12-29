package dz.ubma.sportsbooking.ui.admin

import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import dz.ubma.sportsbooking.data.repository.AdminRepository

class AdminDashboardViewModel(
    private val repository: AdminRepository
) : ViewModel() {

    // null = the number could not be loaded
    private val _usersCount = MutableLiveData<Long?>()
    val usersCount: LiveData<Long?> = _usersCount

    private val _fieldsCount = MutableLiveData<Long?>()
    val fieldsCount: LiveData<Long?> = _fieldsCount

    private val _bookingsCount = MutableLiveData<Long?>()
    val bookingsCount: LiveData<Long?> = _bookingsCount

    private val _pendingFieldsCount = MutableLiveData<Long?>()
    val pendingFieldsCount: LiveData<Long?> = _pendingFieldsCount

    fun loadCounts() {
        load("users", _usersCount)
        load("fields", _fieldsCount)
        load("bookings", _bookingsCount)

        repository.countPendingFields { count, error ->
            if (error != null) {
                Log.e("ADMIN_DASHBOARD", "Counting the pending fields failed", error)
            }
            _pendingFieldsCount.value = count
        }
    }

    private fun load(collection: String, target: MutableLiveData<Long?>) {
        repository.countDocuments(collection) { count, error ->
            if (error != null) {
                Log.e("ADMIN_DASHBOARD", "Counting $collection failed", error)
            }
            target.value = count
        }
    }
}

class AdminDashboardViewModelFactory(
    private val repository: AdminRepository
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(AdminDashboardViewModel::class.java)) {
            return AdminDashboardViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
