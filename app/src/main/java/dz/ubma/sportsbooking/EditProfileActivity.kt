package dz.ubma.sportsbooking

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.lifecycle.ViewModelProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import dz.ubma.sportsbooking.data.repository.UserRepository
import dz.ubma.sportsbooking.ui.profile.ProfileViewModel
import dz.ubma.sportsbooking.ui.profile.ProfileViewModelFactory

/** The user changes their name and phone number. The email is shown but cannot be changed. */
class EditProfileActivity : ProtectedActivity() {

    private lateinit var viewModel: ProfileViewModel
    private lateinit var etName: EditText
    private lateinit var etPhone: EditText

    // The form is filled only once, so it never erases what the user is typing
    private var isFilled = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Authentication guard: nobody signed in -> Login (back stack cleared)
        if (!requireAuthenticated()) return
        val userId = FirebaseAuth.getInstance().currentUser?.uid ?: return

        setContentView(R.layout.activity_edit_profile)
        isFilled = savedInstanceState?.getBoolean(KEY_FILLED) ?: false

        val factory = ProfileViewModelFactory(
            UserRepository(FirebaseFirestore.getInstance()),
            userId
        )
        viewModel = ViewModelProvider(this, factory)[ProfileViewModel::class.java]

        etName = findViewById(R.id.etEditProfileName)
        etPhone = findViewById(R.id.etEditProfilePhone)

        val etEmail = findViewById<EditText>(R.id.etEditProfileEmail)
        etEmail.isEnabled = false
        etEmail.alpha = 0.6f

        // Photos need Firebase Storage, which the project does not use yet
        findViewById<View>(R.id.layoutEditProfilePhoto).visibility = View.GONE

        val btnSave = findViewById<Button>(R.id.btnSaveProfileChanges)
        val saveText = btnSave.text
        btnSave.isEnabled = isFilled
        btnSave.setOnClickListener { save() }

        findViewById<Button>(R.id.btnCancelEditProfile).setOnClickListener { finish() }

        viewModel.profile.observe(this) { profile ->
            etEmail.setText(profile.email)

            if (!isFilled) {
                isFilled = true
                etName.setText(profile.fullName)
                etPhone.setText(profile.phone)
                btnSave.isEnabled = true
            }
        }

        viewModel.isSaving.observe(this) { isSaving ->
            btnSave.isEnabled = !isSaving && isFilled
            btnSave.text = if (isSaving) "SAVING..." else saveText
        }

        viewModel.saved.observe(this) { saved ->
            if (saved) {
                showMessage("Profile updated!")
                finish()
            }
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
    }

    override fun onStop() {
        if (::viewModel.isInitialized) viewModel.stopListening()
        super.onStop()
    }

    // Called by ProtectedActivity right before signing out
    override fun onBeforeLogout() {
        viewModel.stopListening()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(KEY_FILLED, isFilled)
    }

    private fun save() {
        val name = etName.text.toString().trim()
        val phone = etPhone.text.toString().trim()

        // The length limits are the same as in firestore.rules
        when {
            name.isEmpty() -> showInputError(etName, "Enter your full name")
            name.length > 100 -> showInputError(etName, "Maximum 100 characters")
            phone.isNotEmpty() && !PHONE_PATTERN.matches(phone) ->
                showInputError(etPhone, "Enter a valid phone number")
            else -> viewModel.save(name, phone)
        }
    }

    private fun showInputError(input: EditText, message: String) {
        input.error = message
        input.requestFocus()
    }

    private fun showMessage(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    companion object {
        private const val KEY_FILLED = "is_filled"

        // Examples: 0555123456 or +213 555 123 456
        private val PHONE_PATTERN = Regex("""\+?[0-9 ]{8,20}""")
    }
}
