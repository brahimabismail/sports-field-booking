package dz.ubma.sportsbooking

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.core.view.GravityCompat
import androidx.drawerlayout.widget.DrawerLayout
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import dz.ubma.sportsbooking.data.model.Field
import dz.ubma.sportsbooking.data.model.UserRole
import dz.ubma.sportsbooking.data.model.isVisible
import dz.ubma.sportsbooking.data.repository.UserRepository

class HomeActivity : ProtectedActivity() {

    private val TAG = "HOME_FLOW"

    // How many fields are shown on Home (the rest is under "See All")
    private val homeFieldsLimit = 3

    private lateinit var db: FirebaseFirestore
    private lateinit var adapter: HomeFieldAdapter
    private lateinit var tvHomeFieldsEmpty: TextView
    private lateinit var drawerLayout: DrawerLayout

    private var fieldsListener: ListenerRegistration? = null
    private var notificationBell: NotificationBell? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Authentication guard: nobody signed in -> Login (back stack cleared)
        if (!requireAuthenticated()) return

        db = FirebaseFirestore.getInstance()

        setContentView(R.layout.activity_home)

        drawerLayout = findViewById(R.id.drawerLayout)

        val etSearchField = findViewById<EditText>(R.id.etSearchField)
        val btnBrowseFields = findViewById<Button>(R.id.btnBrowseFields)
        val tvSeeAll = findViewById<TextView>(R.id.tvSeeAll)
        val rvHomeFields = findViewById<RecyclerView>(R.id.rvHomeFields)
        tvHomeFieldsEmpty = findViewById(R.id.tvHomeFieldsEmpty)

        // Fields list
        adapter = HomeFieldAdapter { field ->
            startActivity(FieldDetailsActivity.newIntent(this, field))
        }
        rvHomeFields.layoutManager = LinearLayoutManager(this)
        rvHomeFields.adapter = adapter

        // Open the full list
        btnBrowseFields.setOnClickListener { openFields() }
        tvSeeAll.setOnClickListener { openFields() }

        // Search: opens the fields list with the typed text
        etSearchField.setOnEditorActionListener { _, _, _ ->
            val search = etSearchField.text.toString().trim()

            if (search.isNotEmpty()) {
                openFields(search)
            } else {
                showMessage("Enter a field name")
            }

            true
        }

        setupDrawer()

        // Header notifications button, with the number of new notifications
        FirebaseAuth.getInstance().currentUser?.uid?.let { userId ->
            notificationBell = NotificationBell(this, userId, UserRole.USER)
        }

        // Bottom navigation (Home is the current screen)
        findViewById<View>(R.id.navBookings).setOnClickListener { openMyBookings() }
        findViewById<View>(R.id.navProfile).setOnClickListener { openProfile() }
        findViewById<View>(R.id.navSettings).setOnClickListener { comingSoon("Settings") }

        // Back button: close the drawer first, otherwise normal behavior
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (drawerLayout.isDrawerOpen(GravityCompat.START)) {
                    drawerLayout.closeDrawer(GravityCompat.START)
                } else {
                    isEnabled = false
                    onBackPressedDispatcher.onBackPressed()
                }
            }
        })
    }

    // Navigation drawer: menu icon opens it, Logout is its last item
    private fun setupDrawer() {
        findViewById<View>(R.id.btnMenu).setOnClickListener {
            drawerLayout.openDrawer(GravityCompat.START)
        }

        findViewById<TextView>(R.id.tvDrawerEmail).text =
            FirebaseAuth.getInstance().currentUser?.email ?: ""

        drawerItem(R.id.drawerHome) { /* already on Home: just close the drawer */ }
        drawerItem(R.id.drawerFields) { openFields() }
        drawerItem(R.id.drawerBookings) { openMyBookings() }
        drawerItem(R.id.drawerProfile) { openProfile() }
        drawerItem(R.id.drawerSettings) { comingSoon("Settings") }

        // Logout: reuses the single logout flow of ProtectedActivity
        drawerItem(R.id.drawerLogout) { confirmLogout() }
    }

    private fun drawerItem(viewId: Int, action: () -> Unit) {
        findViewById<View>(viewId).setOnClickListener {
            drawerLayout.closeDrawer(GravityCompat.START)
            action()
        }
    }

    override fun onStart() {
        super.onStart()
        if (::adapter.isInitialized) {
            startListeningFields()
            showUserName()
        }
        notificationBell?.startListening()
    }

    override fun onStop() {
        stopListeningFields()
        notificationBell?.stopListening()
        super.onStop()
    }

    // Called by ProtectedActivity right before signing out
    override fun onBeforeLogout() {
        stopListeningFields()
        notificationBell?.stopListening()
    }

    // Loads the first fields from Firestore, and updates them automatically
    private fun startListeningFields() {
        tvHomeFieldsEmpty.text = "Loading fields..."
        tvHomeFieldsEmpty.visibility = View.VISIBLE

        fieldsListener = db.collection("fields")
            .orderBy("name")
            .addSnapshotListener { snapshot, error ->

                if (error != null) {
                    Log.e(TAG, "Loading fields failed", error)
                    adapter.submitList(emptyList())
                    tvHomeFieldsEmpty.text = "Could not load fields."
                    tvHomeFieldsEmpty.visibility = View.VISIBLE
                    return@addSnapshotListener
                }

                val fields = snapshot?.toObjects(Field::class.java).orEmpty()
                    .filter { it.isVisible() }
                    .take(homeFieldsLimit)
                adapter.submitList(fields)

                if (fields.isEmpty()) {
                    tvHomeFieldsEmpty.text = "No fields available yet."
                    tvHomeFieldsEmpty.visibility = View.VISIBLE
                } else {
                    tvHomeFieldsEmpty.visibility = View.GONE
                }
            }
    }

    private fun stopListeningFields() {
        fieldsListener?.remove()
        fieldsListener = null
    }

    private fun openFields(search: String? = null) {
        val intent = Intent(this, FieldsActivity::class.java)
        if (search != null) {
            intent.putExtra("search", search)
        }
        startActivity(intent)
    }

    // Loaded each time Home is shown, so a changed name appears immediately
    private fun showUserName() {
        val userId = FirebaseAuth.getInstance().currentUser?.uid ?: return

        UserRepository(db).getFullName(userId) { name, _ ->
            if (!name.isNullOrBlank()) {
                findViewById<TextView>(R.id.tvUserName).text = "Welcome, $name"
            }
        }
    }

    private fun openProfile() {
        startActivity(Intent(this, ProfileActivity::class.java))
    }

    private fun openMyBookings() {
        startActivity(Intent(this, MyBookingsActivity::class.java))
    }

    private fun comingSoon(feature: String) {
        showMessage("$feature is coming soon")
    }

    private fun showMessage(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }
}