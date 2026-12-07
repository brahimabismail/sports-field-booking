package dz.ubma.sportsbooking

import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.util.Log
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import android.content.Intent
class FieldsActivity : ProtectedActivity() {

    private val TAG = "FIELDS_FLOW"

    // true = adds the 3 sample fields the first time (only if the "fields"
    // collection is empty). Set it back to false afterwards.
    private val seedSampleData = true

    private lateinit var db: FirebaseFirestore
    private lateinit var adapter: FieldAdapter

    private lateinit var rvFields: RecyclerView
    private lateinit var progressBar: ProgressBar
    private lateinit var tvEmpty: TextView
    private lateinit var tvFieldsCount: TextView
    private lateinit var etFieldSearch: EditText

    // category (0 = all, 5, 7, 11) -> its filter button
    private lateinit var filterButtons: Map<Long, Button>

    private var listener: ListenerRegistration? = null

    // Data and current filters
    private var allFields: List<Field> = emptyList()
    private var selectedCategory = 0L
    private var searchQuery = ""
    private var hasLoaded = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Authentication guard: nobody signed in -> Login (back stack cleared)
        if (!requireAuthenticated()) return

        setContentView(R.layout.activity_fields)

        db = FirebaseFirestore.getInstance()

        rvFields = findViewById(R.id.rvFields)
        progressBar = findViewById(R.id.progressBar)
        tvEmpty = findViewById(R.id.tvEmpty)
        tvFieldsCount = findViewById(R.id.tvFieldsCount)
        etFieldSearch = findViewById(R.id.etFieldSearch)

        // Back
        findViewById<TextView>(R.id.btnBack).setOnClickListener { finish() }

        // List
        adapter = FieldAdapter { field ->

            val intent = Intent(this, FieldDetailsActivity::class.java).apply {
                putExtra("field_id", field.id)
                putExtra("field_name", field.name)
                putExtra("field_location", field.location)
                putExtra("field_capacity", field.capacity)
                putExtra("field_price", field.price)
                putExtra("field_description", field.description)
                putExtra("field_image", field.imageUrl)
            }

            startActivity(intent)
        }
        rvFields.layoutManager = LinearLayoutManager(this)
        rvFields.adapter = adapter

        // Filter buttons
        filterButtons = mapOf(
            0L to findViewById<Button>(R.id.btnFilterAll),
            5L to findViewById<Button>(R.id.btnFilterFive),
            7L to findViewById<Button>(R.id.btnFilterSeven),
            11L to findViewById<Button>(R.id.btnFilterEleven)
        )
        filterButtons.forEach { (category, button) ->
            button.setOnClickListener {
                selectedCategory = category
                updateFilterButtons()
                applyFilters()
            }
        }
        updateFilterButtons()

        // Search (by field name or location, while typing)
        etFieldSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, st: Int, c: Int, a: Int) {}
            override fun onTextChanged(s: CharSequence?, st: Int, b: Int, c: Int) {}
            override fun afterTextChanged(s: Editable?) {
                searchQuery = s?.toString()?.trim().orEmpty()
                applyFilters()
            }
        })

        // Opened from the Home search box? Prefill the search text.
        intent.getStringExtra("search")?.let { etFieldSearch.setText(it) }

        if (seedSampleData) {
            SampleData.seedFieldsIfEmpty(db)
        }
    }

    // Listen to Firestore while the screen is visible:
    // any change in the database appears automatically in the list.
    override fun onStart() {
        super.onStart()
        if (::db.isInitialized) {
            startListening()
        }
    }

    override fun onStop() {
        listener?.remove()
        listener = null
        super.onStop()
    }

    private fun startListening() {
        progressBar.visibility = View.VISIBLE
        tvEmpty.visibility = View.GONE

        listener = db.collection("fields")
            .orderBy("name")
            .addSnapshotListener { snapshot, error ->

                progressBar.visibility = View.GONE

                if (error != null) {
                    Log.e(TAG, "Loading fields failed", error)
                    allFields = emptyList()
                    adapter.submitList(emptyList())
                    tvFieldsCount.text = "0 Fields"
                    tvEmpty.text = "Could not load fields.\n${error.localizedMessage}"
                    tvEmpty.visibility = View.VISIBLE
                    return@addSnapshotListener
                }

                allFields = snapshot?.toObjects(Field::class.java) ?: emptyList()
                hasLoaded = true
                Log.d(TAG, "Loaded ${allFields.size} fields")

                applyFilters()
            }
    }

    // Applies the selected category and the search text to the loaded fields
    private fun applyFilters() {
        val q = searchQuery.lowercase()

        val filtered = allFields.filter { field ->
            val matchesCategory = selectedCategory == 0L || field.capacity == selectedCategory
            val matchesSearch = q.isEmpty() ||
                    field.name.lowercase().contains(q) ||
                    field.location.lowercase().contains(q)
            matchesCategory && matchesSearch
        }

        adapter.submitList(filtered)
        tvFieldsCount.text = if (filtered.size == 1) "1 Field" else "${filtered.size} Fields"

        if (!hasLoaded) return

        if (filtered.isEmpty()) {
            tvEmpty.text = if (allFields.isEmpty()) {
                "No fields available yet."
            } else {
                "No fields match your search."
            }
            tvEmpty.visibility = View.VISIBLE
        } else {
            tvEmpty.visibility = View.GONE
        }
    }

    // Selected filter = green button, the others = white button
    private fun updateFilterButtons() {
        filterButtons.forEach { (category, button) ->
            val selected = category == selectedCategory
            button.backgroundTintList = ColorStateList.valueOf(
                getColor(if (selected) R.color.color_primary else R.color.button_secondary)
            )
            button.setTextColor(
                getColor(if (selected) R.color.background_main else R.color.text_secondary)
            )
        }
    }
}