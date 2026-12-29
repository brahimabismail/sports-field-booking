package dz.ubma.sportsbooking

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private val handler = Handler(Looper.getMainLooper())

    private val goToNextScreen = Runnable {

        // Signed in -> the page of the user's role, otherwise -> Login
        HomeRouter.open(this) { openLogin() }
    }

    private fun openLogin() {

        // Navigate and clear the previous screen
        val intent = Intent(this, LoginActivity::class.java).apply {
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
