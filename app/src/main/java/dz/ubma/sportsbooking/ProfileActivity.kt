package dz.ubma.sportsbooking

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.lifecycle.ViewModelProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import dz.ubma.sportsbooking.data.model.UserProfile
import dz.ubma.sportsbooking.data.repository.UserRepository
import dz.ubma.sportsbooking.ui.profile.ProfileViewModel
import dz.ubma.sportsbooking.ui.profile.ProfileViewModelFactory

/** Personal information, password change, support and logout. */
class ProfileActivity : ProtectedActivity() {

    private lateinit var viewModel: ProfileViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Authentication guard: nobody signed in -> Login (back stack cleared)
        if (!requireAuthenticated()) return
        val userId = FirebaseAuth.getInstance().currentUser?.uid ?: return

        setContentView(R.layout.activity_profile)

        val factory = ProfileViewModelFactory(
            UserRepository(FirebaseFirestore.getInstance()),
            userId
        )
        viewModel = ViewModelProvider(this, factory)[ProfileViewModel::class.java]

        findViewById<Button>(R.id.btnEditProfile).setOnClickListener {
            startActivity(Intent(this, EditProfileActivity::class.java))
        }
        findViewById<View>(R.id.tvChangePassword).setOnClickListener { confirmPasswordReset() }
        findViewById<View>(R.id.tvHelpSupport).setOnClickListener { contactSupport() }
        findViewById<Button>(R.id.btnLogout).setOnClickListener { confirmLogout() }

        viewModel.profile.observe(this) { showProfile(it) }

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
    }

    override fun onStop() {
        if (::viewModel.isInitialized) viewModel.stopListening()
        super.onStop()
    }

    // Called by ProtectedActivity right before signing out
    override fun onBeforeLogout() {
        viewModel.stopListening()
    }

    private fun showProfile(profile: UserProfile) {
        setText(R.id.tvProfileAvatar, profile.fullName.take(1).uppercase().ifEmpty { "U" })
        setText(R.id.tvProfileName, profile.fullName)
        setText(R.id.tvProfileEmail, profile.email)
        setText(R.id.tvProfileRole, profile.role.uppercase())
        setText(R.id.tvProfileFullName, profile.fullName)
        setText(R.id.tvProfileInfoEmail, profile.email)
        setText(R.id.tvProfilePhone, profile.phone.ifBlank { "Not added yet" })
    }

    private fun setText(viewId: Int, text: String) {
        findViewById<TextView>(viewId).text = text
    }

    private fun confirmPasswordReset() {
        val email = FirebaseAuth.getInstance().currentUser?.email

        if (email.isNullOrBlank()) {
            showMessage("Your account has no email address.")
            return
        }

        AlertDialog.Builder(this)
            .setTitle("Change password")
            .setMessage("We will send a link to $email to choose a new password.")
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Send link") { _, _ -> sendPasswordReset(email) }
            .show()
    }

    private fun sendPasswordReset(email: String) {
        FirebaseAuth.getInstance().sendPasswordResetEmail(email)
            .addOnCompleteListener(this) { task ->
                if (task.isSuccessful) {
                    showMessage("Link sent. Check your inbox and your spam folder.")
                } else {
                    Log.e("PROFILE_FLOW", "Sending the password link failed", task.exception)
                    showMessage("Could not send the link. Please try again later.")
                }
            }
    }

    private fun contactSupport() {
        val subject = Uri.encode("FootBook support")
        val intent = Intent(
            Intent.ACTION_SENDTO,
            Uri.parse("mailto:$SUPPORT_EMAIL?subject=$subject")
        )

        try {
            startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            // No email app on this phone: show the address instead
            AlertDialog.Builder(this)
                .setTitle("Help & Support")
                .setMessage("Contact us at $SUPPORT_EMAIL")
                .setPositiveButton("OK", null)
                .show()
        }
    }

    private fun showMessage(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }

    companion object {
        private const val SUPPORT_EMAIL = "abdennour.houache2006@gmail.com"
    }
}
