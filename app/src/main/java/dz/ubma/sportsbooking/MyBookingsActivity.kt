package dz.ubma.sportsbooking

import android.content.DialogInterface
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.RatingBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import dz.ubma.sportsbooking.data.model.Booking
import dz.ubma.sportsbooking.data.repository.BookingRepository
import dz.ubma.sportsbooking.data.repository.ReviewRepository
import dz.ubma.sportsbooking.ui.booking.MyBookingsViewModel
import dz.ubma.sportsbooking.ui.booking.MyBookingsViewModelFactory

/** The customer follows their bookings, and can cancel them before they start. */
class MyBookingsActivity : ProtectedActivity() {

    private lateinit var viewModel: MyBookingsViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Authentication guard: nobody signed in -> Login (back stack cleared)
        if (!requireAuthenticated()) return
        val userId = FirebaseAuth.getInstance().currentUser?.uid ?: return

        setContentView(R.layout.activity_my_bookings)

        val db = FirebaseFirestore.getInstance()
        val factory = MyBookingsViewModelFactory(
            BookingRepository(db),
            ReviewRepository(db),
            userId
        )
        viewModel = ViewModelProvider(this, factory)[MyBookingsViewModel::class.java]

        val adapter = MyBookingAdapter(
            onCancelClick = { booking -> confirmCancel(booking) },
            onCallClick = { phone -> openDialer(phone) },
            onRateClick = { booking -> askReview(booking) }
        )
        val rvMyBookings = findViewById<RecyclerView>(R.id.rvMyBookings)
        rvMyBookings.layoutManager = LinearLayoutManager(this)
        rvMyBookings.adapter = adapter

        // Hidden until we know that the tab is really empty
        val layoutEmpty = findViewById<View>(R.id.layoutEmptyBookings)
        layoutEmpty.visibility = View.GONE

        val tvUpcoming = findViewById<TextView>(R.id.tvUpcomingBookings)
        val tvPast = findViewById<TextView>(R.id.tvPastBookings)
        tvUpcoming.setOnClickListener { viewModel.selectTab(true) }
        tvPast.setOnClickListener { viewModel.selectTab(false) }

        viewModel.showUpcoming.observe(this) { upcoming ->
            styleTab(tvUpcoming, upcoming)
            styleTab(tvPast, !upcoming)
        }

        viewModel.bookings.observe(this) { bookings ->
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

    private fun styleTab(tab: TextView, isSelected: Boolean) {
        // The layout tints the first tab, which would hide the color set here
        tab.backgroundTintList = null
        tab.setBackgroundColor(
            if (isSelected) getColor(R.color.button_primary) else Color.TRANSPARENT
        )
        tab.setTextColor(
            getColor(if (isSelected) R.color.background_main else R.color.text_secondary)
        )
    }

    private fun askReview(booking: Booking) {
        val content = layoutInflater.inflate(R.layout.dialog_review, null)
        val ratingBar = content.findViewById<RatingBar>(R.id.ratingReview)
        val etComment = content.findViewById<EditText>(R.id.etReviewComment)

        val dialog = AlertDialog.Builder(this)
            .setTitle(booking.fieldName)
            .setMessage("Everyone will see your first name, your rating and your comment.")
            .setView(content)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Send", null)
            .create()

        // Set here, so that a missing rating keeps the dialog open
        dialog.setOnShowListener {
            dialog.getButton(DialogInterface.BUTTON_POSITIVE).setOnClickListener {
                val rating = ratingBar.rating.toInt()

                if (rating < 1) {
                    Toast.makeText(this, "Choose from 1 to 5 stars", Toast.LENGTH_SHORT).show()
                } else {
                    viewModel.rate(booking, rating, etComment.text.toString().trim())
                    dialog.dismiss()
                }
            }
        }
        dialog.show()
    }

    private fun confirmCancel(booking: Booking) {
        val dialog = AlertDialog.Builder(this)
            .setTitle("Cancel booking")
            .setMessage(
                "${booking.fieldName}\n${BookingFormat.dateTime(booking)}\n\n" +
                        "Do you want to cancel this booking?"
            )
            .setNegativeButton("Keep it", null)
            .setPositiveButton("Cancel booking") { _, _ -> viewModel.cancel(booking) }
            .create()

        dialog.setOnShowListener {
            dialog.getButton(DialogInterface.BUTTON_POSITIVE)
                .setTextColor(getColor(R.color.error_color))
        }
        dialog.show()
    }
}
