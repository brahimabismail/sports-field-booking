package dz.ubma.sportsbooking

import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.ImageView
import com.bumptech.glide.Glide
import android.graphics.Color
import android.graphics.drawable.ColorDrawable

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
        val name = intent.getStringExtra("field_name") ?: "Football Field"
        val location = intent.getStringExtra("field_location") ?: "Unknown location"
        val capacity = intent.getLongExtra("field_capacity", 5L)
        val price = intent.getLongExtra("field_price", 3000L)
        val description = intent.getStringExtra("field_description")
            ?: "A modern football field with excellent facilities."
        val imageUrl = intent.getStringExtra("field_image") ?: ""

        val green = ColorDrawable(getColor(R.color.background_elevated))

        Glide.with(this)
            .load(imageUrl.ifBlank { null })
            .placeholder(green)
            .error(green)
            .centerCrop()
            .into(ivFieldImage)

        // Display field information
        tvFieldName.text = name
        tvFieldLocation.text = "📍 $location"
        tvFieldType.text = "Players: $capacity vs $capacity"
        tvFieldPrice.text = "$price DA"
        tvFieldDescription.text = description

        btnBack.setOnClickListener {
            finish()
        }

        btnBookNow.setOnClickListener {
            // Booking screen will be connected later
        }
    }
}
