package dz.ubma.sportsbooking

import android.widget.TextView
import androidx.lifecycle.ViewModelProvider
import com.google.firebase.firestore.FirebaseFirestore
import dz.ubma.sportsbooking.data.model.BookingStatus
import dz.ubma.sportsbooking.data.model.ownerReason
import dz.ubma.sportsbooking.data.model.shownStatus
import dz.ubma.sportsbooking.ui.admin.AdminBooking
import dz.ubma.sportsbooking.ui.admin.AdminBookingsViewModel
import dz.ubma.sportsbooking.ui.admin.AdminListViewModel
import dz.ubma.sportsbooking.ui.admin.AdminListViewModelFactory

/** The admin follows every booking of the platform, without changing them. */
class AdminBookingsActivity : AdminListActivity<AdminBooking>() {

    override val layoutId = R.layout.activity_admin_bookings
    override val listId = R.id.rvAdminBookings
    override val emptyId = R.id.layoutAdminBookingsEmpty
    override val searchId = R.id.etAdminBookingSearch

    override val tabs = mapOf(
        R.id.tvAdminBookingFilterAll to null,
        R.id.tvAdminBookingFilterPending to BookingStatus.PENDING,
        R.id.tvAdminBookingFilterConfirmed to BookingStatus.CONFIRMED,
        R.id.tvAdminBookingFilterRejected to BookingStatus.REJECTED
    )

    override fun createViewModel(): AdminListViewModel<AdminBooking> {
        val factory = AdminListViewModelFactory(FirebaseFirestore.getInstance())
        return ViewModelProvider(this, factory)[AdminBookingsViewModel::class.java]
    }

    override fun createAdapter() = AdminBookingAdapter { item ->
        val booking = item.booking
        showDetails(
            booking.fieldName,
            listOf(
                "Location: ${booking.fieldLocation}",
                "Owner: ${item.ownerName}",
                "Customer: ${booking.customerName}",
                "Email: ${booking.customerEmail}",
                BookingFormat.dateTime(booking),
                "Duration: ${BookingFormat.duration(booking.durationHours)}",
                "Price: ${booking.totalPrice} DA",
                "Status: ${booking.shownStatus}",
                if (booking.ownerReason.isBlank()) "" else "Reason: ${booking.ownerReason}"
            ).filter { it.isNotEmpty() }
        )
    }

    override fun showCounts(items: List<AdminBooking>) {
        fun show(viewId: Int, count: Int) {
            findViewById<TextView>(viewId).text = count.toString()
        }
        show(R.id.tvAdminTotalBookings, items.size)
        show(R.id.tvAdminPendingBookings, items.count { it.booking.shownStatus == BookingStatus.PENDING })
        show(R.id.tvAdminConfirmedBookings, items.count { it.booking.shownStatus == BookingStatus.CONFIRMED })
        show(R.id.tvAdminRejectedBookings, items.count { it.booking.shownStatus == BookingStatus.REJECTED })
    }
}
