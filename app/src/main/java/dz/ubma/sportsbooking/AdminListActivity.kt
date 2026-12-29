package dz.ubma.sportsbooking

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import dz.ubma.sportsbooking.ui.admin.AdminListViewModel

/** Shared behavior of Manage Users, Manage Fields and Manage Bookings: tabs, search and list. */
abstract class AdminListActivity<T : Any> : ProtectedActivity() {

    protected abstract val layoutId: Int
    protected abstract val listId: Int
    protected abstract val emptyId: Int
    protected abstract val searchId: Int

    /** Tab -> value shown by the tab (null = all). */
    protected abstract val tabs: Map<Int, String?>

    private var listViewModel: AdminListViewModel<T>? = null

    protected abstract fun createViewModel(): AdminListViewModel<T>

    protected abstract fun createAdapter(): ListAdapter<T, *>

    /** Called with the whole list, to update the counters. */
    protected abstract fun showCounts(items: List<T>)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Authentication guard: nobody signed in -> Login (back stack cleared)
        if (!requireAuthenticated()) return

        setContentView(layoutId)

        val viewModel = createViewModel()
        listViewModel = viewModel

        val adapter = createAdapter()
        val list = findViewById<RecyclerView>(listId)
        list.layoutManager = LinearLayoutManager(this)
        list.adapter = adapter

        tabs.forEach { (tabId, value) ->
            findViewById<View>(tabId).setOnClickListener { viewModel.selectFilter(value) }
        }
        showSelectedTab(null)
        showCounts(emptyList())

        findViewById<EditText>(searchId).addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                viewModel.search(s?.toString().orEmpty())
            }
        })

        viewModel.items.observe(this) { showCounts(it) }
        viewModel.filter.observe(this) { showSelectedTab(it) }

        val empty = findViewById<View>(emptyId)
        viewModel.shownItems.observe(this) { items ->
            adapter.submitList(items)
            list.visibility = if (items.isEmpty()) View.GONE else View.VISIBLE
            empty.visibility = if (items.isEmpty()) View.VISIBLE else View.GONE
        }

        viewModel.message.observe(this) { message ->
            if (message != null) {
                Toast.makeText(this, message, Toast.LENGTH_LONG).show()
                viewModel.messageShown()
            }
        }
    }

    override fun onStart() {
        super.onStart()
        listViewModel?.startListening()
    }

    override fun onStop() {
        listViewModel?.stopListening()
        super.onStop()
    }

    override fun onBeforeLogout() {
        listViewModel?.stopListening()
    }

    private fun showSelectedTab(selected: String?) {
        tabs.forEach { (tabId, value) ->
            val tab = findViewById<TextView>(tabId)
            val isSelected = value == selected

            tab.setBackgroundResource(
                if (isSelected) R.drawable.button_primary else R.drawable.bg_login_card
            )
            tab.setTextColor(
                getColor(if (isSelected) R.color.background_main else R.color.text_primary)
            )
        }
    }

    protected fun confirm(title: String, message: String, action: String, onConfirmed: () -> Unit) {
        AlertDialog.Builder(this)
            .setTitle(title)
            .setMessage(message)
            .setNegativeButton("Cancel", null)
            .setPositiveButton(action) { _, _ -> onConfirmed() }
            .show()
    }

    protected fun showDetails(title: String, lines: List<String>) {
        AlertDialog.Builder(this)
            .setTitle(title)
            .setMessage(lines.joinToString("\n"))
            .setPositiveButton("Close", null)
            .show()
    }
}
