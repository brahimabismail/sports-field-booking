package dz.ubma.sportsbooking

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException

class LoginActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var etEmail: EditText
    private lateinit var etPassword: EditText
    private lateinit var btnLogin: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        auth = FirebaseAuth.getInstance()

        // NEW: if the user is already signed in, skip the login screen
        if (auth.currentUser != null) {
            // (the start screen opens the right page for the user's role)
            startActivity(Intent(this, MainActivity::class.java))
            finish()
            return
        }

        setContentView(R.layout.activity_login)

        etEmail = findViewById(R.id.etEmail)
        etPassword = findViewById(R.id.etPassword)

        // Show / Hide Password
        etPassword.setupPasswordToggle()

        btnLogin = findViewById(R.id.btnLogin)
        val tvRegister = findViewById<TextView>(R.id.tvRegister)
        val tvForgotPassword =
            findViewById<TextView>(R.id.tvForgotPassword)

        btnLogin.setOnClickListener {
            attemptLogin()
        }

        tvRegister.setOnClickListener {
            startActivity(
                Intent(this, RegisterActivity::class.java)
            )
        }

        tvForgotPassword.setOnClickListener {
            val intent = Intent(
                this,
                ForgotPasswordActivity::class.java
            )

            intent.putExtra(
                "email",
                etEmail.text.toString().trim()
            )

            startActivity(intent)
        }

        // Only once, not again after a rotation
        if (savedInstanceState == null && intent.getBooleanExtra(EXTRA_BLOCKED, false)) {
            showBlockedMessage()
        }
    }

    private fun resetLoginButton() {
        btnLogin.isEnabled = true
        btnLogin.text = "LOGIN"
    }

    private fun attemptLogin() {

        val email = etEmail.text.toString().trim()
        val password = etPassword.text.toString()

        // Validate email
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            etEmail.error = "Invalid email address"
            return
        }

        // Validate password
        if (password.isEmpty()) {
            etPassword.error = "Enter your password"
            return
        }

        // Loading state
        btnLogin.isEnabled = false
        btnLogin.text = "Logging in..."

        // Firebase Authentication
        auth.signInWithEmailAndPassword(email, password)
            .addOnCompleteListener(this) { task ->

                if (task.isSuccessful) {

                    Toast.makeText(
                        this,
                        "Login successful!",
                        Toast.LENGTH_SHORT
                    ).show()

                    // Home, Owner or Admin dashboard, depending on the role.
                    // The button stays disabled while the role is loading.
                    HomeRouter.open(this) { resetLoginButton() }

                } else {

                    resetLoginButton()

                    // NEW: friendly, readable error messages
                    val errorMessage = when (val e = task.exception) {
                        is FirebaseAuthInvalidUserException,
                        is FirebaseAuthInvalidCredentialsException ->
                            "Incorrect email or password."

                        is FirebaseNetworkException ->
                            "No internet connection. Please check your network."

                        is FirebaseTooManyRequestsException ->
                            "Too many attempts. Please try again later."

                        else ->
                            e?.localizedMessage
                                ?: "Login failed. Please try again."
                    }

                    Toast.makeText(
                        this,
                        errorMessage,
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
    }

    private fun showBlockedMessage() {
        AlertDialog.Builder(this)
            .setTitle("Account blocked")
            .setMessage("Your account has been blocked by the administrator.")
            .setPositiveButton("OK", null)
            .show()
    }

    companion object {
        private const val EXTRA_BLOCKED = "account_blocked"

        /** Opens Login with the "account blocked" message, and clears the back stack. */
        fun blockedIntent(context: Context): Intent =
            Intent(context, LoginActivity::class.java).apply {
                putExtra(EXTRA_BLOCKED, true)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
    }
}
