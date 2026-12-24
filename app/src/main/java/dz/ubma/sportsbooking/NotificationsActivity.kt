package dz.ubma.sportsbooking

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import dz.ubma.sportsbooking.data.model.AppNotification
import dz.ubma.sportsbooking.data.model.NotificationTarget
import dz.ubma.sportsbooking.data.model.UserRole
import dz.ubma.sportsbooking.ui.notifications.NotificationsViewModel

/** What happened to the bookings and the fields of the user. The content depends on the role. */
class NotificationsActivity : ProtectedActivity() {

    private lateinit var viewModel: NotificationsViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Authentication guard: nobody signed in -> Login (back stack cleared)
        if (!requireAuthenticated()) return
        val userId = FirebaseAuth.getInstance().currentUser?.uid ?: return

        setContentView(R.layout.activity_notifications)

        viewModel = NotificationBell.createViewModel(
            this,
            userId,
            intent.getStringExtra(EXTRA_ROLE) ?: UserRole.USER,
            marksAsSeen = true
        )

        val adapter = NotificationAdapter { notification -> open(notification) }
        val rvNotifications = findViewById<RecyclerView>(R.id.rvNotifications)
        rvNotifications.layoutManager = LinearLayoutManager(this)
        rvNotifications.adapter = adapter

        val layoutEmpty = findViewById<View>(R.id.layoutNotificationsEmpty)

        viewModel.notifications.observe(this) { notifications ->
            adapter.submitList(notifications)
            layoutEmpty.visibility = if (notifications.isEmpty()) View.VISIBLE else View.GONE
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

    private fun open(notification: AppNotification) {
        val screen = when (notification.target) {
            NotificationTarget.MY_BOOKINGS -> MyBookingsActivity::class.java
            NotificationTarget.OWNER_BOOKINGS -> OwnerBookingsActivity::class.java
            NotificationTarget.ADMIN_FIELDS -> AdminFieldsActivity::class.java
            NotificationTarget.OWNER_FIELDS -> {
                // The owner's fields are on the dashboard, just behind this screen
                finish()
                return
            }
        }
        startActivity(Intent(this, screen))
    }

    companion object {
        private const val EXTRA_ROLE = "role"

        fun newIntent(context: Context, role: String): Intent =
            Intent(context, NotificationsActivity::class.java).putExtra(EXTRA_ROLE, role)
    }
}
