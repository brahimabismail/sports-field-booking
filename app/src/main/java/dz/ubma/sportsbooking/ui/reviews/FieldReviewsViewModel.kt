package dz.ubma.sportsbooking.ui.reviews

import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.google.firebase.firestore.ListenerRegistration
import dz.ubma.sportsbooking.data.model.Review
import dz.ubma.sportsbooking.data.repository.ReviewRepository

/** Reviews shown on the Field Details screen. */
class FieldReviewsViewModel(
    private val repository: ReviewRepository,
    private val fieldId: String
) : ViewModel() {

    private val _reviews = MutableLiveData<List<Review>>()
    val reviews: LiveData<List<Review>> = _reviews

    private val _message = MutableLiveData<String?>()
    val message: LiveData<String?> = _message

    private var listener: ListenerRegistration? = null

    fun startListening() {
        stopListening()

        listener = repository.listenToFieldReviews(fieldId) { reviews, error ->
            if (error != null) {
                Log.e(TAG, "Loading the reviews failed", error)
            } else {
                _reviews.value = reviews.orEmpty()
            }
        }
    }

    fun stopListening() {
        listener?.remove()
        listener = null
    }

    fun delete(review: Review) {
        repository.deleteReview(review) { error ->
            if (error != null) Log.e(TAG, "Deleting the review failed", error)

            _message.value = if (error == null) {
                "Review deleted"
            } else {
                "Could not delete the review. Please try again."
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
        private const val TAG = "REVIEWS_FLOW"
    }
}

class FieldReviewsViewModelFactory(
    private val repository: ReviewRepository,
    private val fieldId: String
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(FieldReviewsViewModel::class.java)) {
            return FieldReviewsViewModel(repository, fieldId) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
