package dz.ubma.sportsbooking

import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import com.google.firebase.firestore.FirebaseFirestore
import dz.ubma.sportsbooking.data.repository.BookingRepository
import dz.ubma.sportsbooking.data.repository.FieldRepository
import dz.ubma.sportsbooking.data.repository.NotificationStore
import dz.ubma.sportsbooking.data.repository.ReviewRepository
import dz.ubma.sportsbooking.ui.notifications.NotificationsViewModel
import dz.ubma.sportsbooking.ui.notifications.NotificationsViewModelFactory

/**
 * The bell of the Home, Owner and Admin pages (view_notification_bell.xml):
 * shows the number of new notifications and opens the Notifications screen.
 */
class NotificationBell(activity: AppCompatActivity, userId: String, role: String) {

    private val viewModel: NotificationsViewModel = createViewModel(
        activity, userId, role, marksAsSeen = false
    )

    init {
        val badge = activity.findViewById<TextView>(R.id.tvNotificationBadge)

        activity.findViewById<View>(R.id.btnNotifications).setOnClickListener {
            activity.startActivity(NotificationsActivity.newIntent(activity, role))
        }

        viewModel.newCount.observe(activity) { count ->
            badge.visibility = if (count > 0) View.VISIBLE else View.GONE
            badge.text = if (count > 9) "9+" else count.toString()
        }
    }

    fun startListening() = viewModel.startListening()

    fun stopListening() = viewModel.stopListening()

    companion object {
        fun createViewModel(
            activity: AppCompatActivity,
            userId: String,
            role: String,
            marksAsSeen: Boolean
        ): NotificationsViewModel {
            val db = FirebaseFirestore.getInstance()
            val factory = NotificationsViewModelFactory(
                BookingRepository(db),
                FieldRepository(db),
                ReviewRepository(db),
                NotificationStore(activity),
                userId,
                role,
                marksAsSeen
            )
            return ViewModelProvider(activity, factory)[NotificationsViewModel::class.java]
        }
    }
}
