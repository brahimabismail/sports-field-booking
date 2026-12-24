package dz.ubma.sportsbooking

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import android.widget.ImageView
import android.widget.Toast
import com.bumptech.glide.Glide
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import dz.ubma.sportsbooking.data.model.Field

class FieldDetailsActivity : ProtectedActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!requireAuthenticated()) return
        setContentView(R.layout.activity_field_details)

        val tvFieldName = findViewById<TextView>(R.id.tvFieldName)
        val tvFieldLocation = findViewById<TextView>(R.id.tvFieldLocation)
        val tvFieldType = findViewById<TextView>(R.id.tvFieldType)
        val tvFieldDescription =
            findViewById<TextView>(R.id.tvFieldDescription)
        val tvFieldPrice = findViewById<TextView>(R.id.tvFieldPrice)

        val ivFieldImage = findViewById<ImageView>(R.id.ivFieldImage)

        val btnBack = findViewById<TextView>(R.id.btnBack)
        val btnBookNow = findViewById<Button>(R.id.btnBookNow)

        // Receive field information
        val field = intent.getField()

        val green = ColorDrawable(getColor(R.color.background_elevated))

        Glide.with(this)
            .load(field.imageUrl.ifBlank { null })
            .placeholder(green)
            .error(green)
            .centerCrop()
            .into(ivFieldImage)

        // Display field information
        tvFieldName.text = field.name
        tvFieldLocation.text = "📍 ${field.location}"
        tvFieldType.text = "Players: ${field.capacity} vs ${field.capacity}"
        tvFieldPrice.text = "${field.price} DA"
        tvFieldDescription.text = field.description.ifBlank { "No description." }

        findViewById<TextView>(R.id.tvFieldHours).text =
            "Open: ${BookingFormat.hour(field.openHour.toInt())} - " +
                    BookingFormat.hour(field.closeHour.toInt())
        findViewById<Button>(R.id.btnOpenMap).setOnClickListener { openMap(field.location) }

        btnBack.setOnClickListener {
            finish()
        }

        // The admin only reads the information
        if (!intent.getBooleanExtra(EXTRA_CAN_BOOK, true)) {
            btnBookNow.visibility = View.GONE
        }

        btnBookNow.setOnClickListener {
            if (field.ownerId.isBlank()) {
                // Old sample fields have no owner who could accept the request
                Toast.makeText(
                    this,
                    "This field cannot be booked online yet.",
                    Toast.LENGTH_LONG
                ).show()
            } else {
                startActivity(Intent(this, BookingActivity::class.java).putField(field))
            }
        }
    }

    companion object {
        private const val EXTRA_CAN_BOOK = "can_book"

        fun newIntent(context: Context, field: Field, canBook: Boolean = true): Intent =
            Intent(context, FieldDetailsActivity::class.java)
                .putField(field)
                .putExtra(EXTRA_CAN_BOOK, canBook)
    }
}
