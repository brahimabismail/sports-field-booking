package dz.ubma.sportsbooking.ui.booking

import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import dz.ubma.sportsbooking.data.model.Booking
import dz.ubma.sportsbooking.data.model.BookingStatus
import dz.ubma.sportsbooking.data.model.isUpcoming
import dz.ubma.sportsbooking.data.repository.BookingRepository

/**
 * Loads the phone number of the other person of each accepted booking.
 * The number is readable only after the acceptance (see firestore.rules).
 */
class ContactPhones(
    private val repository: BookingRepository,
    private val otherUserId: (Booking) -> String
) {

    // Booking id -> phone number
    private val _phones = MutableLiveData<Map<String, String>>()
    val phones: LiveData<Map<String, String>> = _phones

    private val requestedIds = mutableSetOf<String>()

    fun load(bookings: List<Booking>) {
        bookings
            .filter { it.status == BookingStatus.CONFIRMED && it.isUpcoming() }
            .filter { requestedIds.add(it.id) }
            .forEach { booking ->
                repository.getContactPhone(booking.id, otherUserId(booking)) { phone, error ->
                    if (error != null) {
                        // Tried again with the next change of the list
                        requestedIds.remove(booking.id)
                        Log.e("CONTACT_PHONES", "Loading the phone number failed", error)
                    } else if (!phone.isNullOrBlank()) {
                        _phones.value = _phones.value.orEmpty() + (booking.id to phone)
                    }
                }
            }
    }
}
