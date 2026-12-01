package dz.ubma.sportsbooking

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth

class HomeActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth

    // Session guard: if the user becomes signed out for any reason
    // (logout, account deleted/disabled, expired session), leave Home.
    private val authListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        if (firebaseAuth.currentUser == null) {
            goToLogin()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        auth = FirebaseAuth.getInstance()

        // Nobody signed in? Never show Home.
        if (auth.currentUser == null) {
            goToLogin()
            return
        }

        setContentView(R.layout.activity_home)

        // Search
        val etSearchField = findViewById<EditText>(R.id.etSearchField)

        // Categories
        val btnFivePlayers = findViewById<Button>(R.id.btnFivePlayers)
        val btnSevenPlayers = findViewById<Button>(R.id.btnSevenPlayers)
        val btnElevenPlayers = findViewById<Button>(R.id.btnElevenPlayers)

        // Booking buttons
        val btnBookField1 = findViewById<Button>(R.id.btnBookField1)
        val btnBookField2 = findViewById<Button>(R.id.btnBookField2)

        // Logout button
        val btnLogout = findViewById<Button>(R.id.btnLogout)

        // Open Fields List
        fun openFields() {
            val intent = Intent(this, FieldsActivity::class.java)
            startActivity(intent)
        }

        // Categories
        btnFivePlayers.setOnClickListener {
            openFields()
        }

        btnSevenPlayers.setOnClickListener {
            openFields()
        }

        btnElevenPlayers.setOnClickListener {
            openFields()
        }

        // Search
        etSearchField.setOnEditorActionListener { _, _, _ ->
            val search = etSearchField.text.toString().trim()

            if (search.isNotEmpty()) {
                openFields()
            } else {
                showMessage("Enter a field name")
            }

            true
        }

        // Booking buttons
        btnBookField1.setOnClickListener {
            openFields()
        }

        btnBookField2.setOnClickListener {
            openFields()
        }

        // Logout
        btnLogout.setOnClickListener {
            confirmLogout()
        }
    }

    override fun onStart() {
        super.onStart()
        auth.addAuthStateListener(authListener)
    }

    override fun onStop() {
        super.onStop()
        auth.removeAuthStateListener(authListener)
    }

    private fun confirmLogout() {
        AlertDialog.Builder(this)
            .setTitle("Logout")
            .setMessage("Are you sure you want to log out?")
            .setPositiveButton("Logout") { _, _ -> logout() }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun logout() {
        // Stop listening first, so the redirect below runs only once
        auth.removeAuthStateListener(authListener)

        // 1) Sign out from Firebase
        auth.signOut()

        // 2) Go back to Login
        goToLogin()
    }

    private fun goToLogin() {
        val intent = Intent(this, LoginActivity::class.java).apply {
            // 3) Clear the whole back stack: pressing Back on the Login screen
            //    exits the app and can never return to Home.
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        startActivity(intent)
        finish()
    }

    private fun showMessage(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }
}