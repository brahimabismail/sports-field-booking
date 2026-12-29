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
import androidx.appcompat.app.AlertDialog
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.firestore.FirebaseFirestore
import dz.ubma.sportsbooking.data.model.Field
import dz.ubma.sportsbooking.data.model.Review
import dz.ubma.sportsbooking.data.repository.ReviewRepository
import dz.ubma.sportsbooking.ui.reviews.FieldReviewsViewModel
import dz.ubma.sportsbooking.ui.reviews.FieldReviewsViewModelFactory

class FieldDetailsActivity : ProtectedActivity() {

    private lateinit var reviewsViewModel: FieldReviewsViewModel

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
        findViewById<Button>(R.id.btnOpenMap).setOnClickListener { openMap(field) }

        btnBack.setOnClickListener {
            finish()
        }

        showReviews(field)

        // The admin and the owner only read the information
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

    private fun showReviews(field: Field) {
        val factory = FieldReviewsViewModelFactory(
            ReviewRepository(FirebaseFirestore.getInstance()),
            field.id
        )
        reviewsViewModel = ViewModelProvider(this, factory)[FieldReviewsViewModel::class.java]

        val canDelete = intent.getBooleanExtra(EXTRA_CAN_DELETE_REVIEWS, false)
        val adapter = ReviewAdapter(
            onDeleteClick = if (canDelete) { review -> confirmDelete(review) } else null
        )
        val rvReviews = findViewById<RecyclerView>(R.id.rvReviews)
        rvReviews.layoutManager = LinearLayoutManager(this)
        rvReviews.adapter = adapter

        val tvRating = findViewById<TextView>(R.id.tvFieldRating)
        tvRating.text = ReviewFormat.average(field)

        reviewsViewModel.reviews.observe(this) { reviews ->
            adapter.submitList(reviews)
            tvRating.text = ReviewFormat.average(
                reviews.sumOf { it.rating },
                reviews.size.toLong()
            )
            findViewById<View>(R.id.tvReviewsEmpty).visibility =
                if (reviews.isEmpty()) View.VISIBLE else View.GONE
        }

        reviewsViewModel.message.observe(this) { message ->
            if (message != null) {
                Toast.makeText(this, message, Toast.LENGTH_LONG).show()
                reviewsViewModel.messageShown()
            }
        }
    }

    private fun confirmDelete(review: Review) {
        AlertDialog.Builder(this)
            .setTitle("Delete review")
            .setMessage("Delete the review of ${review.customerName}? This cannot be undone.")
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Delete") { _, _ -> reviewsViewModel.delete(review) }
            .show()
    }

    override fun onStart() {
        super.onStart()
        if (::reviewsViewModel.isInitialized) reviewsViewModel.startListening()
    }

    override fun onStop() {
        if (::reviewsViewModel.isInitialized) reviewsViewModel.stopListening()
        super.onStop()
    }

    // Called by ProtectedActivity right before signing out
    override fun onBeforeLogout() {
        reviewsViewModel.stopListening()
    }

    companion object {
        private const val EXTRA_CAN_BOOK = "can_book"
        private const val EXTRA_CAN_DELETE_REVIEWS = "can_delete_reviews"

        fun newIntent(
            context: Context,
            field: Field,
            canBook: Boolean = true,
            canDeleteReviews: Boolean = false
        ): Intent =
            Intent(context, FieldDetailsActivity::class.java)
                .putField(field)
                .putExtra(EXTRA_CAN_BOOK, canBook)
                .putExtra(EXTRA_CAN_DELETE_REVIEWS, canDeleteReviews)
    }
}
