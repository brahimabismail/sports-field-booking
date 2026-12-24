package dz.ubma.sportsbooking

import android.content.DialogInterface
import android.os.Bundle
import android.text.InputFilter
import android.text.InputType
import android.view.View
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import dz.ubma.sportsbooking.data.model.Booking
import dz.ubma.sportsbooking.data.model.BookingStatus
import dz.ubma.sportsbooking.data.model.shownStatus
import dz.ubma.sportsbooking.data.repository.BookingRepository
import dz.ubma.sportsbooking.data.repository.UserRepository
import dz.ubma.sportsbooking.ui.owner.OwnerBookingsViewModel
import dz.ubma.sportsbooking.ui.owner.OwnerBookingsViewModelFactory

/** The owner accepts or rejects the booking requests of their fields. */
class OwnerBookingsActivity : ProtectedActivity() {

    private lateinit var viewModel: OwnerBookingsViewModel

    // Tab -> status shown by the tab (null = all)
    private val tabs = mapOf(
        R.id.tvOwnerFilterAll to null,
        R.id.tvOwnerFilterPending to BookingStatus.PENDING,
        R.id.tvOwnerFilterConfirmed to BookingStatus.CONFIRMED,
        R.id.tvOwnerFilterRejected to BookingStatus.REJECTED
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Authentication guard: nobody signed in -> Login (back stack cleared)
        if (!requireAuthenticated()) return
        val ownerId = FirebaseAuth.getInstance().currentUser?.uid ?: return

        setContentView(R.layout.activity_owner_bookings)

        val db = FirebaseFirestore.getInstance()
        val factory = OwnerBookingsViewModelFactory(
            BookingRepository(db),
            UserRepository(db),
            ownerId
        )
        viewModel = ViewModelProvider(this, factory)[OwnerBookingsViewModel::class.java]

        val adapter = OwnerBookingAdapter(
            onAcceptClick = { booking ->
                confirm("Accept booking", "Accept", booking) { viewModel.accept(booking) }
            },
            onRejectClick = { booking ->
                askReason("Reject booking", "Reject", isRequired = false, booking) { reason ->
                    viewModel.reject(booking, reason)
                }
            },
            onCallClick = { phone -> openDialer(phone) },
            onCancelClick = { booking ->
                askReason("Cancel booking", "Cancel booking", isRequired = true, booking) { reason ->
                    viewModel.cancel(booking, reason)
                }
            }
        )
        val rvOwnerBookings = findViewById<RecyclerView>(R.id.rvOwnerBookings)
        rvOwnerBookings.layoutManager = LinearLayoutManager(this)
        rvOwnerBookings.adapter = adapter

        tabs.forEach { (tabId, status) ->
            findViewById<View>(tabId).setOnClickListener { viewModel.selectFilter(status) }
        }
        showSelectedTab(null)
        showCounts(emptyList())

        val layoutEmpty = findViewById<View>(R.id.layoutOwnerEmptyBookings)

        viewModel.allBookings.observe(this) { showCounts(it) }
        viewModel.filter.observe(this) { showSelectedTab(it) }

        viewModel.shownBookings.observe(this) { bookings ->
            adapter.submitList(bookings)
            layoutEmpty.visibility = if (bookings.isEmpty()) View.VISIBLE else View.GONE
        }

        viewModel.phones.observe(this) { adapter.setPhones(it) }

        viewModel.message.observe(this) { message ->
            if (message != null) {
                Toast.makeText(this, message, Toast.LENGTH_LONG).show()
                viewModel.messageShown()
            }
        }
    }

    override fun onStart() {
        super.onStart()
        if (::viewModel.isInitialized) viewModel.startListening()
    }

    override fun onStop() {
        if (::viewModel.isInitialized) viewModel.stopListening()
        super.onStop()
    }

    // Called by ProtectedActivity right before signing out
    override fun onBeforeLogout() {
        viewModel.stopListening()
    }

    private fun showCounts(bookings: List<Booking>) {
        fun show(viewId: Int, status: String) {
            findViewById<TextView>(viewId).text = bookings.count { it.shownStatus == status }.toString()
        }
        show(R.id.tvOwnerPendingCount, BookingStatus.PENDING)
        show(R.id.tvOwnerConfirmedCount, BookingStatus.CONFIRMED)
        show(R.id.tvOwnerRejectedCount, BookingStatus.REJECTED)
    }

    private fun showSelectedTab(selected: String?) {
        tabs.forEach { (tabId, status) ->
            val tab = findViewById<TextView>(tabId)
            val isSelected = status == selected

            tab.setBackgroundResource(
                if (isSelected) R.drawable.bg_login_input else R.drawable.bg_login_card
            )
            tab.setTextColor(
                getColor(if (isSelected) R.color.button_primary else R.color.text_secondary)
            )
        }
    }

    private fun askReason(
        title: String,
        action: String,
        isRequired: Boolean,
        booking: Booking,
        onConfirmed: (String) -> Unit
    ) {
        val input = EditText(this).apply {
            hint = if (isRequired) "Reason" else "Reason (optional)"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            // Same limit as in firestore.rules
            filters = arrayOf<InputFilter>(InputFilter.LengthFilter(200))
        }

        val margin = (20 * resources.displayMetrics.density).toInt()
        val container = FrameLayout(this).apply {
            setPadding(margin, 0, margin, 0)
            addView(input)
        }

        val dialog = AlertDialog.Builder(this)
            .setTitle(title)
            .setMessage(
                "${booking.customerName}\n${BookingFormat.dateTime(booking)}\n\n" +
                        "The customer will see the reason."
            )
            .setView(container)
            .setNegativeButton("Back", null)
            .setPositiveButton(action, null)
            .create()

        // Set here, so that a missing reason keeps the dialog open
        dialog.setOnShowListener {
            dialog.getButton(DialogInterface.BUTTON_POSITIVE).setOnClickListener {
                val reason = input.text.toString().trim()

                if (isRequired && reason.isEmpty()) {
                    input.error = "Write a reason for the customer"
                } else {
                    onConfirmed(reason)
                    dialog.dismiss()
                }
            }
        }
        dialog.show()
    }

    private fun confirm(title: String, action: String, booking: Booking, onConfirmed: () -> Unit) {
        AlertDialog.Builder(this)
            .setTitle(title)
            .setMessage(
                "${booking.customerName}\n${booking.fieldName}\n${BookingFormat.dateTime(booking)}"
            )
            .setNegativeButton("Cancel", null)
            .setPositiveButton(action) { _, _ -> onConfirmed() }
            .show()
    }
}
