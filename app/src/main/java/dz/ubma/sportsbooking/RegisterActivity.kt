package dz.ubma.sportsbooking

import android.util.Log
import android.os.SystemClock
import android.os.Bundle
import android.util.Patterns
import android.widget.Button
import android.widget.EditText
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast
import android.content.Intent
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore

class RegisterActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    private lateinit var etFullName: EditText
    private lateinit var etEmail: EditText
    private lateinit var etPassword: EditText
    private lateinit var etConfirmPassword: EditText
    private lateinit var rgAccountType: RadioGroup
    private lateinit var btnRegister: Button
    private val TAG = "REGISTER_FLOW"
    private var startTime = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        setContentView(R.layout.activity_register)

        etFullName = findViewById(R.id.etFullName)
        etEmail = findViewById(R.id.etEmail)
        etPassword = findViewById(R.id.etPassword)
        etConfirmPassword = findViewById(R.id.etConfirmPassword)

        rgAccountType = findViewById(R.id.rgAccountType)

        // Show/hide password icons (hidden by default)
        etPassword.setupPasswordToggle()
        etConfirmPassword.setupPasswordToggle()

        btnRegister = findViewById(R.id.btnRegister)
        val tvLogin = findViewById<TextView>(R.id.tvLogin)

        btnRegister.setOnClickListener {
            createAccount()
        }

        tvLogin.setOnClickListener {
            finish()
        }
    }

    private fun createAccount() {

        val name = etFullName.text.toString().trim()
        val email = etEmail.text.toString().trim()
        val password = etPassword.text.toString()
        val confirmPassword = etConfirmPassword.text.toString()

        // Only "user" or "owner" can be chosen here. Admin is never offered,
        // and the Firestore rules reject it as well.
        val role = if (rgAccountType.checkedRadioButtonId == R.id.rbOwner) {
            "owner"
        } else {
            "user"
        }

        // Validate inputs

        if (name.isEmpty()) {
            etFullName.error = "Enter your full name"
            return
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            etEmail.error = "Invalid email address"
            return
        }

        if (password.length < 6) {
            etPassword.error = "Password must contain at least 6 characters"
            return
        }

        if (password != confirmPassword) {
            etConfirmPassword.error = "Passwords do not match"
            return
        }
        startTime = SystemClock.elapsedRealtime()
        Log.d(TAG, "Registration started")

        // Show loading state

        btnRegister.isEnabled = false
        btnRegister.text = "Creating account..."

        Log.d(TAG, "Sending Authentication request")

        // Create Firebase account

        auth.createUserWithEmailAndPassword(email, password)
            .addOnCompleteListener(this) { task ->
                Log.d(
                    TAG,
                    "Authentication callback after ${SystemClock.elapsedRealtime() - startTime} ms"
                )

                if (task.isSuccessful) {

                    val firebaseUser = auth.currentUser

                    if (firebaseUser == null) {
                        showError("Account created, but session is unavailable.")
                        return@addOnCompleteListener
                    }

                    val userId = firebaseUser.uid

                    val user = hashMapOf(
                        "uid" to userId,
                        "fullName" to name,
                        // Firebase may normalize the address (e.g. to lowercase), and the
                        // rules compare this value with the one in the login token.
                        "email" to (firebaseUser.email ?: email),
                        "role" to role,
                        "createdAt" to System.currentTimeMillis()
                    )
                    Log.d(TAG, "Sending Firestore request")

                    // Save user profile in Firestore

                    db.collection("users")
                        .document(userId)
                        .set(user)
                        .addOnSuccessListener {
                            Log.d(
                                TAG,
                                "Firestore SUCCESS after ${SystemClock.elapsedRealtime() - startTime} ms"
                            )

                            // CHANGE 1: Firebase automatically signs the new user in.
                            // Sign out so the user must log in manually.
                            // (Done AFTER the profile is saved, otherwise the write
                            // would be rejected by the security rules.)
                            auth.signOut()

                            Toast.makeText(
                                this,
                                "Account created successfully! Please log in.",
                                Toast.LENGTH_LONG
                            ).show()

                            // CHANGE 2: go to the Login screen instead of Home
                            goToLogin()
                        }
                        .addOnFailureListener { exception ->
                            Log.e(TAG, "Firestore FAILED", exception)

                            undoAccountCreation(firebaseUser)
                        }

                } else {

                    val errorMessage =
                        task.exception?.localizedMessage
                            ?: "Something went wrong. Please try again."

                    showError("Registration failed: $errorMessage")
                }
            }
    }

    // The login account exists but its profile was not saved. Remove the account
    // so the user can register again with the same email.
    private fun undoAccountCreation(firebaseUser: FirebaseUser) {
        firebaseUser.delete().addOnCompleteListener { task ->
            if (task.isSuccessful) {
                showError("Registration failed. Please try again.")
            } else {
                Log.e(TAG, "Could not remove incomplete account", task.exception)
                auth.signOut()
                showError(
                    "Your profile could not be saved, and this email may already be in use. " +
                            "Please contact support."
                )
            }
        }
    }

    // CHANGE 3: helper that opens LoginActivity and reuses it if it is already
    // in the back stack (no duplicate login screens)
    private fun goToLogin() {
        val intent = Intent(this, LoginActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        startActivity(intent)
        finish()
    }

    private fun showError(message: String) {

        btnRegister.isEnabled = true
        btnRegister.text = "CREATE ACCOUNT"

        Toast.makeText(
            this,
            message,
            Toast.LENGTH_LONG
        ).show()
    }
}
