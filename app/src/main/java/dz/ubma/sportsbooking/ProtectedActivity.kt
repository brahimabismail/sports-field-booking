package dz.ubma.sportsbooking

import android.content.DialogInterface
import android.content.Intent
import android.graphics.Color
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import dz.ubma.sportsbooking.data.repository.UserRepository

/**
 * Base class for every screen that requires a signed-in user
 * (Home, Fields, and any future Bookings / Profile / Settings screen).
 *
 * It provides, in ONE place:
 *  1) the authentication guard (checked on create, on resume, and live while visible)
 *  2) the logout flow (confirmation dialog -> sign out -> Login with cleared back stack)
 *
 * Usage in a protected screen:
 *     class MyActivity : ProtectedActivity() {
 *         override fun onCreate(savedInstanceState: Bundle?) {
 *             super.onCreate(savedInstanceState)
 *             if (!requireAuthenticated()) return
 *             ...
 *         }
 *     }
 */
abstract class ProtectedActivity : AppCompatActivity() {

    private var redirecting = false

    // Leaves the screen as soon as an admin blocks the account
    private var accountListener: ListenerRegistration? = null

    // Live guard: leaves the screen if the user becomes signed out for any reason
    // (logout, account deleted/disabled, expired session).
    private val authListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        if (firebaseAuth.currentUser == null) {
            redirectToLogin()
        }
    }

    /** Returns true if a user is signed in. Otherwise redirects to Login and returns false. */
    protected fun requireAuthenticated(): Boolean {
        if (FirebaseAuth.getInstance().currentUser == null) {
            redirectToLogin()
            return false
        }
        return true
    }

    override fun onStart() {
        super.onStart()
        FirebaseAuth.getInstance().addAuthStateListener(authListener)
        startAccountListener()
    }

    // Re-checked every time the screen comes back to the foreground
    override fun onResume() {
        super.onResume()
        requireAuthenticated()
    }

    override fun onStop() {
        stopAccountListener()
        FirebaseAuth.getInstance().removeAuthStateListener(authListener)
        super.onStop()
    }

    private fun startAccountListener() {
        stopAccountListener()
        val userId = FirebaseAuth.getInstance().currentUser?.uid ?: return

        accountListener = UserRepository(FirebaseFirestore.getInstance())
            .listenToProfile(userId) { profile, _ ->
                if (profile?.isBlocked == true) {
                    signOutSafely()
                    leaveTo(LoginActivity.blockedIntent(this))
                }
            }
    }

    private fun stopAccountListener() {
        accountListener?.remove()
        accountListener = null
    }

    /** Called right before signing out. Override to stop Firestore listeners, etc. */
    protected open fun onBeforeLogout() {}

    /** Shows the "Cancel / Logout" confirmation dialog. */
    protected fun confirmLogout() {
        val dialog = AlertDialog.Builder(this)
            .setTitle("Logout")
            .setMessage("Are you sure you want to log out?")
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Logout") { _, _ -> logout() }
            .create()

        // Subtle red for the destructive action
        dialog.setOnShowListener {
            dialog.getButton(DialogInterface.BUTTON_POSITIVE)
                .setTextColor(getColor(R.color.error_color))
        }
        dialog.show()
    }

    // The single logout implementation of the whole app
    private fun logout() {
        // 1) Clear the Firebase session
        signOutSafely()

        // 2) Go to Login and clear the back stack
        redirectToLogin()
    }

    private fun signOutSafely() {
        // Stop listening first, so nothing runs after the sign out
        FirebaseAuth.getInstance().removeAuthStateListener(authListener)
        stopAccountListener()
        onBeforeLogout()

        FirebaseAuth.getInstance().signOut()
    }

    private fun redirectToLogin() {
        val intent = Intent(this, LoginActivity::class.java).apply {
            // Clears the whole back stack: Back on the Login screen exits the app
            // and can never return to an authenticated screen.
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        leaveTo(intent)
    }

    private fun leaveTo(intent: Intent) {
        if (redirecting) return
        redirecting = true

        startActivity(intent)
        finish()
    }
}