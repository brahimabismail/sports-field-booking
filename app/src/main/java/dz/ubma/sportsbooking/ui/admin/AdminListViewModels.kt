package dz.ubma.sportsbooking.ui.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import dz.ubma.sportsbooking.data.model.Booking
import dz.ubma.sportsbooking.data.model.Field
import dz.ubma.sportsbooking.data.model.FieldStatus
import dz.ubma.sportsbooking.data.model.UserProfile
import dz.ubma.sportsbooking.data.model.shownStatus
import dz.ubma.sportsbooking.data.repository.BookingRepository
import dz.ubma.sportsbooking.data.repository.FieldRepository
import dz.ubma.sportsbooking.data.repository.UserRepository

data class AdminField(val field: Field, val ownerName: String)

data class AdminBooking(val booking: Booking, val ownerName: String)

class AdminUsersViewModel(
    private val userRepository: UserRepository
) : AdminListViewModel<UserProfile>() {

    override fun createListeners(): List<ListenerRegistration> = listOf(
        userRepository.listenToUsers { users, error ->
            if (error != null) loadingFailed(error) else setItems(users.orEmpty())
        }
    )

    override fun filterValue(item: UserProfile) = item.role

    override fun searchTexts(item: UserProfile) = listOf(item.fullName, item.email)

    fun setBlocked(user: UserProfile, blocked: Boolean) {
        runAction(if (blocked) "User blocked" else "User unblocked") { onResult ->
            userRepository.setBlocked(user.id, blocked, onResult)
        }
    }
}

class AdminFieldsViewModel(
    private val fieldRepository: FieldRepository,
    private val userRepository: UserRepository
) : AdminListViewModel<AdminField>() {

    private var fields: List<Field>? = null
    private var ownerNames: Map<String, String> = emptyMap()

    override fun createListeners(): List<ListenerRegistration> = listOf(
        fieldRepository.listenToAllFields { result, error ->
            if (error != null) {
                loadingFailed(error)
            } else {
                fields = result.orEmpty()
                combine()
            }
        },
        // Fields only contain the id of their owner
        userRepository.listenToUsers { users, _ ->
            ownerNames = users.orEmpty().associate { it.id to it.fullName }
            combine()
        }
    )

    override fun filterValue(item: AdminField) = item.field.status

    override fun searchTexts(item: AdminField) =
        listOf(item.field.name, item.field.location, item.ownerName)

    fun setStatus(field: Field, status: String) {
        val message = if (status == FieldStatus.ACTIVE) "Field approved" else "Field rejected"

        runAction(message) { onResult ->
            fieldRepository.setStatus(field.id, status, onResult)
        }
    }

    private fun combine() {
        val fields = fields ?: return

        // The fields that wait for an answer come first
        setItems(
            fields
                .sortedBy { it.status != FieldStatus.PENDING }
                .map { AdminField(it, ownerNames[it.ownerId] ?: "No owner") }
        )
    }
}

class AdminBookingsViewModel(
    private val bookingRepository: BookingRepository,
    private val userRepository: UserRepository
) : AdminListViewModel<AdminBooking>() {

    private var bookings: List<Booking>? = null
    private var ownerNames: Map<String, String> = emptyMap()

    override fun createListeners(): List<ListenerRegistration> = listOf(
        bookingRepository.listenToAllBookings { result, error ->
            if (error != null) {
                loadingFailed(error)
            } else {
                bookings = result.orEmpty()
                combine()
            }
        },
        userRepository.listenToUsers { users, _ ->
            ownerNames = users.orEmpty().associate { it.id to it.fullName }
            combine()
        }
    )

    override fun filterValue(item: AdminBooking) = item.booking.shownStatus

    override fun searchTexts(item: AdminBooking) =
        listOf(item.booking.customerName, item.booking.customerEmail, item.booking.fieldName)

    private fun combine() {
        val bookings = bookings ?: return

        // Newest day first
        setItems(
            bookings
                .sortedWith(compareBy({ it.bookingDate }, { it.startHour }))
                .reversed()
                .map { AdminBooking(it, ownerNames[it.ownerId] ?: "Unknown") }
        )
    }
}

class AdminListViewModelFactory(
    private val db: FirebaseFirestore
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        val users = UserRepository(db)

        return when {
            modelClass.isAssignableFrom(AdminUsersViewModel::class.java) ->
                AdminUsersViewModel(users)
            modelClass.isAssignableFrom(AdminFieldsViewModel::class.java) ->
                AdminFieldsViewModel(FieldRepository(db), users)
            modelClass.isAssignableFrom(AdminBookingsViewModel::class.java) ->
                AdminBookingsViewModel(BookingRepository(db), users)
            else -> throw IllegalArgumentException("Unknown ViewModel class")
        } as T
    }
}
