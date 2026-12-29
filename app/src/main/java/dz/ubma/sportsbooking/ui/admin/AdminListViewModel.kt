package dz.ubma.sportsbooking.ui.admin

import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.google.firebase.firestore.ListenerRegistration

/** Shared logic of the three admin lists: loading, tabs, search and messages. */
abstract class AdminListViewModel<T : Any> : ViewModel() {

    // Everything, used for the counters
    private val _items = MutableLiveData<List<T>>()
    val items: LiveData<List<T>> = _items

    // Result of the selected tab and of the search
    private val _shownItems = MutableLiveData<List<T>>()
    val shownItems: LiveData<List<T>> = _shownItems

    // null = the "All" tab
    private val _filter = MutableLiveData<String?>()
    val filter: LiveData<String?> = _filter

    private val _message = MutableLiveData<String?>()
    val message: LiveData<String?> = _message

    private var search = ""
    private var listeners: List<ListenerRegistration> = emptyList()

    // An action is being saved: ignore other clicks until it is finished
    private var isBusy = false

    /** Starts the Firestore listeners, which call [setItems]. */
    protected abstract fun createListeners(): List<ListenerRegistration>

    /** Value compared with the selected tab. */
    protected abstract fun filterValue(item: T): String

    /** Texts in which the search looks. */
    protected abstract fun searchTexts(item: T): List<String>

    fun startListening() {
        stopListening()
        listeners = createListeners()
    }

    fun stopListening() {
        listeners.forEach { it.remove() }
        listeners = emptyList()
    }

    fun selectFilter(value: String?) {
        _filter.value = value
        showFiltered()
    }

    fun search(text: String) {
        search = text.trim()
        showFiltered()
    }

    fun messageShown() {
        _message.value = null
    }

    protected fun setItems(items: List<T>) {
        _items.value = items
        showFiltered()
    }

    protected fun loadingFailed(error: Exception) {
        Log.e(TAG, "Loading the list failed", error)
        _message.value = "Could not load the list."
    }

    /** Runs one action at a time and shows its result. */
    protected fun runAction(successMessage: String, action: ((Exception?) -> Unit) -> Unit) {
        if (isBusy) return
        isBusy = true

        action { error ->
            isBusy = false

            if (error != null) Log.e(TAG, "Admin action failed", error)

            _message.value = if (error == null) {
                successMessage
            } else {
                "The change was not saved. Please try again."
            }
        }
    }

    private fun showFiltered() {
        val items = _items.value ?: return
        val filter = _filter.value

        _shownItems.value = items.filter { item ->
            (filter == null || filterValue(item) == filter) &&
                    (search.isEmpty() ||
                            searchTexts(item).any { it.contains(search, ignoreCase = true) })
        }
    }

    override fun onCleared() {
        stopListening()
        super.onCleared()
    }

    companion object {
        private const val TAG = "ADMIN_FLOW"
    }
}
