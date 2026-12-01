package dz.ubma.sportsbooking

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth

class MainActivity : AppCompatActivity() {

    private val handler = Handler(Looper.getMainLooper())

    private val goToNextScreen = Runnable {

        // Check Firebase authentication session
        val currentUser = FirebaseAuth.getInstance().currentUser

        val destination = if (currentUser != null) {
            HomeActivity::class.java
        } else {
            LoginActivity::class.java
        }

        // Navigate and clear the previous screen
        val intent = Intent(this, destination).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TASK
        }

        startActivity(intent)
        finish()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_splash)

        // Keep the splash screen for 2.5 seconds
        handler.postDelayed(goToNextScreen, 2500)
    }

    override fun onDestroy() {
        handler.removeCallbacks(goToNextScreen)
        super.onDestroy()
    }
}
