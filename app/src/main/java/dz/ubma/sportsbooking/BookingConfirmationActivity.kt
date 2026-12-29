package dz.ubma.sportsbooking

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import dz.ubma.sportsbooking.data.model.Booking

/** Shown after a booking request was sent. The owner still has to accept it. */
class BookingConfirmationActivity : ProtectedActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Authentication guard: nobody signed in -> Login (back stack cleared)
        if (!requireAuthenticated()) return

        setContentView(R.layout.activity_booking_confirmation)

        // Short reference; the full id is only useful in the database
        val reference = intent.getStringExtra("booking_id").orEmpty().take(8).uppercase()

        setText(R.id.tvConfirmationBookingId, reference)
        setText(R.id.tvConfirmationFieldName, intent.getStringExtra("booking_field"))
        setText(R.id.tvConfirmationLocation, intent.getStringExtra("booking_location"))
        setText(
            R.id.tvConfirmationDate,
            BookingFormat.date(intent.getStringExtra("booking_date").orEmpty())
        )
        setText(R.id.tvConfirmationTime, intent.getStringExtra("booking_time"))
        setText(
            R.id.tvConfirmationDuration,
            BookingFormat.duration(intent.getLongExtra("booking_duration", 0L))
        )
        setText(
            R.id.tvConfirmationTotalPrice,
            "${intent.getLongExtra("booking_price", 0L)} DA"
        )

        findViewById<Button>(R.id.btnViewMyBookings).setOnClickListener {
            startActivity(Intent(this, MyBookingsActivity::class.java))
            finish()
        }

        findViewById<Button>(R.id.btnBackToHome).setOnClickListener {
            startActivity(
                Intent(this, HomeActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                }
            )
            finish()
        }
    }

    private fun setText(viewId: Int, text: String?) {
        findViewById<TextView>(viewId).text = text.orEmpty()
    }

    companion object {
        fun newIntent(context: Context, booking: Booking): Intent {
            return Intent(context, BookingConfirmationActivity::class.java).apply {
                putExtra("booking_id", booking.id)
                putExtra("booking_field", booking.fieldName)
                putExtra("booking_location", booking.fieldLocation)
                putExtra("booking_date", booking.bookingDate)
                putExtra("booking_time", "${booking.startTime} - ${booking.endTime}")
                putExtra("booking_duration", booking.durationHours)
                putExtra("booking_price", booking.totalPrice)
            }
        }
    }
}
