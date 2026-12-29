package dz.ubma.sportsbooking.ui.profile

import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.google.firebase.firestore.ListenerRegistration
import dz.ubma.sportsbooking.data.model.UserProfile
import dz.ubma.sportsbooking.data.repository.UserRepository

/** Used by the Profile and Edit Profile screens. */
class ProfileViewModel(
    private val repository: UserRepository,
    private val userId: String
) : ViewModel() {

    private val _profile = MutableLiveData<UserProfile>()
    val profile: LiveData<UserProfile> = _profile

    private val _isSaving = MutableLiveData<Boolean>()
    val isSaving: LiveData<Boolean> = _isSaving

    // true once the changes were saved
    private val _saved = MutableLiveData<Boolean>()
    val saved: LiveData<Boolean> = _saved

    private val _message = MutableLiveData<String?>()
    val message: LiveData<String?> = _message

    private var listener: ListenerRegistration? = null

    fun startListening() {
        stopListening()

        listener = repository.listenToProfile(userId) { profile, error ->
            if (error != null) {
                Log.e(TAG, "Loading the profile failed", error)
                _message.value = "Could not load your profile."
            } else if (profile != null) {
                _profile.value = profile
            }
        }
    }

    fun stopListening() {
        listener?.remove()
        listener = null
    }

    fun save(fullName: String, phone: String) {
        if (_isSaving.value == true) return

        _isSaving.value = true
        repository.updateProfile(userId, fullName, phone) { error ->
            _isSaving.value = false

            if (error != null) {
                Log.e(TAG, "Saving the profile failed", error)
                _message.value = "Could not save your profile. Please try again."
            } else {
                _saved.value = true
            }
        }
    }

    fun messageShown() {
        _message.value = null
    }

    override fun onCleared() {
        stopListening()
        super.onCleared()
    }

    companion object {
        private const val TAG = "PROFILE_FLOW"
    }
}

class ProfileViewModelFactory(
    private val repository: UserRepository,
    private val userId: String
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ProfileViewModel::class.java)) {
            return ProfileViewModel(repository, userId) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
