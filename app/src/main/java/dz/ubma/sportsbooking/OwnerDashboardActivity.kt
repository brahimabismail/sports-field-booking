package dz.ubma.sportsbooking

import android.content.DialogInterface
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import dz.ubma.sportsbooking.data.model.Field
import dz.ubma.sportsbooking.data.model.UserRole
import dz.ubma.sportsbooking.data.repository.BookingRepository
import dz.ubma.sportsbooking.data.repository.FieldRepository
import dz.ubma.sportsbooking.ui.owner.OwnerDashboardViewModel
import dz.ubma.sportsbooking.ui.owner.OwnerDashboardViewModelFactory

class OwnerDashboardActivity : ProtectedActivity() {

    private lateinit var viewModel: OwnerDashboardViewModel
    private var notificationBell: NotificationBell? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Authentication guard: nobody signed in -> Login (back stack cleared)
        if (!requireAuthenticated()) return
        val ownerId = FirebaseAuth.getInstance().currentUser?.uid ?: return

        setContentView(R.layout.activity_owner_dashboard)

        val db = FirebaseFirestore.getInstance()
        val factory = OwnerDashboardViewModelFactory(
            FieldRepository(db),
            BookingRepository(db),
            ownerId
        )
        viewModel = ViewModelProvider(this, factory)[OwnerDashboardViewModel::class.java]

        val adapter = OwnerFieldAdapter(
            onEditClick = { field -> startActivity(EditFieldActivity.newIntent(this, field)) },
            onDeleteClick = { field -> confirmDelete(field) },
            onFieldClick = { field ->
                startActivity(FieldDetailsActivity.newIntent(this, field, canBook = false))
            }
        )
        val rvOwnerFields = findViewById<RecyclerView>(R.id.rvOwnerFields)
        rvOwnerFields.layoutManager = LinearLayoutManager(this)
        rvOwnerFields.adapter = adapter

        // The dashboard already lists every field of the owner
        findViewById<View>(R.id.tvOwnerSeeAll).visibility = View.GONE

        // Hidden until we know that the owner really has no fields
        val layoutOwnerEmpty = findViewById<View>(R.id.layoutOwnerEmpty)
        layoutOwnerEmpty.visibility = View.GONE

        findViewById<Button>(R.id.btnOwnerAddField).setOnClickListener {
            startActivity(Intent(this, AddFieldActivity::class.java))
        }

        val btnBookings = findViewById<Button>(R.id.btnOwnerManageBookings)
        val openBookings = View.OnClickListener {
            startActivity(Intent(this, OwnerBookingsActivity::class.java))
        }
        btnBookings.setOnClickListener(openBookings)
        findViewById<View>(R.id.cardOwnerBookings).setOnClickListener(openBookings)

        notificationBell = NotificationBell(this, ownerId, UserRole.OWNER)

        findViewById<View>(R.id.btnOwnerProfile).setOnClickListener {
            startActivity(Intent(this, ProfileActivity::class.java))
        }
        findViewById<Button>(R.id.btnOwnerLogout).setOnClickListener { confirmLogout() }

        val tvFieldsCount = findViewById<TextView>(R.id.tvOwnerFieldsCount)
        val tvBookingsCount = findViewById<TextView>(R.id.tvOwnerBookingsCount)

        viewModel.fields.observe(this) { fields ->
            adapter.submitList(fields)
            tvFieldsCount.text = fields.size.toString()
            layoutOwnerEmpty.visibility = if (fields.isEmpty()) View.VISIBLE else View.GONE
        }

        viewModel.bookingsCount.observe(this) { count ->
            tvBookingsCount.text = count?.toString() ?: "–"
        }

        viewModel.stats.observe(this) { stats ->
            findViewById<TextView>(R.id.tvOwnerMonthIncome).text =
                stats?.let { "${it.monthIncome} DA" } ?: "–"
            findViewById<TextView>(R.id.tvOwnerTotalIncome).text =
                stats?.let { "${it.totalIncome} DA" } ?: "–"
            findViewById<TextView>(R.id.tvOwnerUpcomingCount).text =
                stats?.upcomingCount?.toString() ?: "–"
        }

        viewModel.pendingCount.observe(this) { count ->
            btnBookings.text =
                if (count > 0) "MANAGE BOOKINGS ($count PENDING)" else "MANAGE BOOKINGS"
        }

        viewModel.error.observe(this) { error ->
            if (error != null) showMessage(error)
        }

        viewModel.message.observe(this) { message ->
            if (message != null) {
                showMessage(message)
                viewModel.messageShown()
            }
        }
    }

    override fun onStart() {
        super.onStart()
        if (::viewModel.isInitialized) viewModel.startListening()
        notificationBell?.startListening()
    }

    override fun onStop() {
        if (::viewModel.isInitialized) viewModel.stopListening()
        notificationBell?.stopListening()
        super.onStop()
    }

    // Called by ProtectedActivity right before signing out
    override fun onBeforeLogout() {
        viewModel.stopListening()
        notificationBell?.stopListening()
    }

    private fun confirmDelete(field: Field) {
        if (!viewModel.canDelete(field)) return

        val dialog = AlertDialog.Builder(this)
            .setTitle("Delete field")
            .setMessage("Delete \"${field.name}\"? This cannot be undone.")
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Delete") { _, _ -> viewModel.deleteField(field) }
            .create()

        dialog.setOnShowListener {
            dialog.getButton(DialogInterface.BUTTON_POSITIVE)
                .setTextColor(getColor(R.color.error_color))
        }
        dialog.show()
    }

    private fun showMessage(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }
}
