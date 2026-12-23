package dz.ubma.sportsbooking

import android.app.DatePickerDialog
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.lifecycle.ViewModelProvider
import com.bumptech.glide.Glide
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import dz.ubma.sportsbooking.data.model.Field
import dz.ubma.sportsbooking.data.repository.BookingRepository
import dz.ubma.sportsbooking.data.repository.UserRepository
import dz.ubma.sportsbooking.ui.booking.BookingSelection
import dz.ubma.sportsbooking.ui.booking.BookingViewModel
import dz.ubma.sportsbooking.ui.booking.BookingViewModelFactory
import java.time.LocalDate
import java.time.ZoneId

/** The user chooses a day, a start hour and an end hour, then sends a request to the owner. */
class BookingActivity : ProtectedActivity() {

    private lateinit var viewModel: BookingViewModel
    private lateinit var field: Field

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Authentication guard: nobody signed in -> Login (back stack cleared)
        if (!requireAuthenticated()) return
        val user = FirebaseAuth.getInstance().currentUser ?: return

        setContentView(R.layout.activity_booking)
        field = intent.getField()

        val db = FirebaseFirestore.getInstance()
        val factory = BookingViewModelFactory(
            BookingRepository(db),
            UserRepository(db),
            field,
            user.uid,
            user.email.orEmpty()
        )
        viewModel = ViewModelProvider(this, factory)[BookingViewModel::class.java]

        showField()
        showSelection(BookingSelection())

        findViewById<TextView>(R.id.tvBookingDate).setOnClickListener { chooseDate() }
        findViewById<TextView>(R.id.tvStartTime).setOnClickListener { chooseStart() }
        findViewById<TextView>(R.id.tvEndTime).setOnClickListener { chooseEnd() }

        val btnConfirm = findViewById<Button>(R.id.btnConfirmBooking)
        val confirmText = btnConfirm.text
        btnConfirm.setOnClickListener { viewModel.send() }

        viewModel.selection.observe(this) { showSelection(it) }

        viewModel.isSending.observe(this) { isSending ->
            btnConfirm.isEnabled = !isSending
            btnConfirm.text = if (isSending) "SENDING..." else confirmText
        }

        viewModel.message.observe(this) { message ->
            if (message != null) {
                showMessage(message)
                viewModel.messageShown()
            }
        }

        viewModel.created.observe(this) { booking ->
            if (booking != null) {
                startActivity(BookingConfirmationActivity.newIntent(this, booking))
                finish()
            }
        }
    }

    private fun showField() {
        findViewById<TextView>(R.id.tvBookingFieldName).text = field.name
        findViewById<TextView>(R.id.tvBookingFieldLocation).text = "📍 ${field.location}"
        findViewById<TextView>(R.id.tvBookingFieldPrice).text = "${field.price} DA / hour"
        findViewById<TextView>(R.id.tvBookingHourlyPrice).text = "${field.price} DA"

        val placeholder = ColorDrawable(getColor(R.color.background_elevated))
        Glide.with(this)
            .load(field.imageUrl.ifBlank { null })
            .placeholder(placeholder)
            .error(placeholder)
            .centerCrop()
            .into(findViewById<ImageView>(R.id.ivBookingFieldImage))
    }

    private fun showSelection(selection: BookingSelection) {
        val start = selection.startHour
        val duration = selection.duration ?: 0

        findViewById<TextView>(R.id.tvBookingDate).text =
            selection.date?.let { BookingFormat.date(it.toString()) } ?: "Select booking date"
        findViewById<TextView>(R.id.tvStartTime).text =
            start?.let { BookingFormat.hour(it) } ?: "Select time"
        findViewById<TextView>(R.id.tvEndTime).text =
            start?.let { BookingFormat.hour(it + duration) } ?: "Select time"
        findViewById<TextView>(R.id.tvBookingDuration).text =
            BookingFormat.duration(duration.toLong())
        findViewById<TextView>(R.id.tvBookingTotalPrice).text = "${field.price * duration} DA"
    }

    private fun chooseDate() {
        val today = LocalDate.now()
        val shown = viewModel.selection.value?.date ?: today

        // Calendar months start at 0 in DatePickerDialog
        val dialog = DatePickerDialog(this, { _, year, month, day ->
            viewModel.selectDate(LocalDate.of(year, month + 1, day))
        }, shown.year, shown.monthValue - 1, shown.dayOfMonth)

        dialog.datePicker.minDate = today.toMillis()
        dialog.datePicker.maxDate = today.plusDays(MAX_DAYS_AHEAD).toMillis()
        dialog.show()
    }

    private fun chooseStart() {
        if (viewModel.selection.value?.date == null) {
            showMessage("Choose a date first")
            return
        }

        val hours = viewModel.freeStartHours()
        when {
            hours == null -> showMessage("Loading the available hours, try again in a moment")
            hours.isEmpty() -> showMessage("No free hours on this day")
            else -> showList("Start time", hours.map { BookingFormat.hour(it) }) { index ->
                viewModel.selectStart(hours[index])
            }
        }
    }

    private fun chooseEnd() {
        val start = viewModel.selection.value?.startHour
        if (start == null) {
            showMessage("Choose a start time first")
            return
        }

        val durations = viewModel.possibleDurations()
        val labels = durations.map {
            "${BookingFormat.hour(start + it)}  (${BookingFormat.duration(it.toLong())})"
        }
        showList("End time", labels) { index -> viewModel.selectDuration(durations[index]) }
    }

    private fun showList(title: String, labels: List<String>, onChosen: (Int) -> Unit) {
        AlertDialog.Builder(this)
            .setTitle(title)
            .setItems(labels.toTypedArray<CharSequence>()) { _, index -> onChosen(index) }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun LocalDate.toMillis(): Long =
        atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

    private fun showMessage(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }

    companion object {
        private const val MAX_DAYS_AHEAD = 30L
    }
}
