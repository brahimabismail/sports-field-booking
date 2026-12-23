package dz.ubma.sportsbooking

import android.content.Intent
import android.util.Log
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import dz.ubma.sportsbooking.data.model.UserRole
import dz.ubma.sportsbooking.data.repository.UserRepository

/** Opens the right first screen for the signed-in user: Home, Owner or Admin dashboard. */
object HomeRouter {

    private const val TAG = "HOME_ROUTER"

    /** [onSignedOut] is called when there is no session, or the user chose to log out. */
    fun open(activity: AppCompatActivity, onSignedOut: () -> Unit) {
        val userId = FirebaseAuth.getInstance().currentUser?.uid

        if (userId == null) {
            onSignedOut()
            return
        }

        UserRepository(FirebaseFirestore.getInstance()).getProfile(userId) { profile, error ->

            // The screen was closed while the role was loading
            if (activity.isFinishing || activity.isDestroyed) return@getProfile

            if (error != null) {
                Log.e(TAG, "Loading the user profile failed", error)
                showRetry(activity, onSignedOut)
                return@getProfile
            }

            if (profile?.isBlocked == true) {
                FirebaseAuth.getInstance().signOut()
                activity.startActivity(LoginActivity.blockedIntent(activity))
                activity.finish()
                return@getProfile
            }

            val destination = when (profile?.role) {
                UserRole.OWNER -> OwnerDashboardActivity::class.java
                UserRole.ADMIN -> AdminDashboardActivity::class.java
                else -> HomeActivity::class.java
            }

            val intent = Intent(activity, destination).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
            activity.startActivity(intent)
            activity.finish()
        }
    }

    private fun showRetry(activity: AppCompatActivity, onSignedOut: () -> Unit) {
        AlertDialog.Builder(activity)
            .setTitle("Connection problem")
            .setMessage("Could not load your account. Please check your internet connection.")
            .setCancelable(false)
            .setPositiveButton("Retry") { _, _ -> open(activity, onSignedOut) }
            .setNegativeButton("Logout") { _, _ ->
                FirebaseAuth.getInstance().signOut()
                onSignedOut()
            }
            .show()
    }
}
