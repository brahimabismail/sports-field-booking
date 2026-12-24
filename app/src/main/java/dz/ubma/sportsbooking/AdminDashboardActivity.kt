package dz.ubma.sportsbooking

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.lifecycle.LiveData
import androidx.lifecycle.ViewModelProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import dz.ubma.sportsbooking.data.model.UserRole
import dz.ubma.sportsbooking.data.repository.AdminRepository
import dz.ubma.sportsbooking.ui.admin.AdminDashboardViewModel
import dz.ubma.sportsbooking.ui.admin.AdminDashboardViewModelFactory

class AdminDashboardActivity : ProtectedActivity() {

    private lateinit var viewModel: AdminDashboardViewModel
    private var notificationBell: NotificationBell? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Authentication guard: nobody signed in -> Login (back stack cleared)
        if (!requireAuthenticated()) return
        val adminId = FirebaseAuth.getInstance().currentUser?.uid ?: return

        setContentView(R.layout.activity_admin_dashboard)

        val factory = AdminDashboardViewModelFactory(
            AdminRepository(FirebaseFirestore.getInstance())
        )
        viewModel = ViewModelProvider(this, factory)[AdminDashboardViewModel::class.java]

        showCount(viewModel.usersCount, R.id.tvAdminTotalUsers)
        showCount(viewModel.fieldsCount, R.id.tvAdminTotalFields)
        showCount(viewModel.bookingsCount, R.id.tvAdminTotalBookings)

        // Complaints do not exist in the database yet
        findViewById<TextView>(R.id.tvAdminTotalComplaints).text = "–"

        notificationBell = NotificationBell(this, adminId, UserRole.ADMIN)

        opens(R.id.layoutAdminManageUsers, AdminUsersActivity::class.java)
        opens(R.id.layoutAdminManageFields, AdminFieldsActivity::class.java)
        opens(R.id.layoutAdminManageBookings, AdminBookingsActivity::class.java)
        comingSoon(R.id.layoutAdminMonitoring, "Platform Monitoring")
        comingSoon(R.id.layoutAdminComplaints, "Complaints & Support")

        findViewById<Button>(R.id.btnAdminLogout).setOnClickListener { confirmLogout() }
    }

    override fun onStart() {
        super.onStart()
        if (::viewModel.isInitialized) viewModel.loadCounts()
        notificationBell?.startListening()
    }

    override fun onStop() {
        notificationBell?.stopListening()
        super.onStop()
    }

    // Called by ProtectedActivity right before signing out
    override fun onBeforeLogout() {
        notificationBell?.stopListening()
    }

    private fun showCount(count: LiveData<Long?>, viewId: Int) {
        val textView = findViewById<TextView>(viewId)
        count.observe(this) { value ->
            textView.text = value?.toString() ?: "–"
        }
    }

    private fun opens(viewId: Int, screen: Class<out ProtectedActivity>) {
        findViewById<View>(viewId).setOnClickListener {
            startActivity(Intent(this, screen))
        }
    }

    private fun comingSoon(viewId: Int, feature: String) {
        findViewById<View>(viewId).setOnClickListener {
            Toast.makeText(this, "$feature is coming soon", Toast.LENGTH_SHORT).show()
        }
    }
}
