package dz.ubma.sportsbooking

import android.widget.TextView
import androidx.lifecycle.ViewModelProvider
import com.google.firebase.firestore.FirebaseFirestore
import dz.ubma.sportsbooking.data.model.FieldStatus
import dz.ubma.sportsbooking.ui.admin.AdminField
import dz.ubma.sportsbooking.ui.admin.AdminFieldsViewModel
import dz.ubma.sportsbooking.ui.admin.AdminListViewModel
import dz.ubma.sportsbooking.ui.admin.AdminListViewModelFactory

/** The admin approves or rejects the fields added by the owners. */
class AdminFieldsActivity : AdminListActivity<AdminField>() {

    private lateinit var viewModel: AdminFieldsViewModel

    override val layoutId = R.layout.activity_admin_fields
    override val listId = R.id.rvAdminFields
    override val emptyId = R.id.layoutAdminFieldsEmpty
    override val searchId = R.id.etAdminFieldSearch

    override val tabs = mapOf(
        R.id.tvAdminFieldFilterAll to null,
        R.id.tvAdminFieldFilterActive to FieldStatus.ACTIVE,
        R.id.tvAdminFieldFilterPending to FieldStatus.PENDING,
        R.id.tvAdminFieldFilterRejected to FieldStatus.REJECTED
    )

    override fun createViewModel(): AdminListViewModel<AdminField> {
        val factory = AdminListViewModelFactory(FirebaseFirestore.getInstance())
        viewModel = ViewModelProvider(this, factory)[AdminFieldsViewModel::class.java]
        return viewModel
    }

    override fun createAdapter() = AdminFieldAdapter(
        onDetailsClick = { item ->
            startActivity(
                FieldDetailsActivity.newIntent(
                    this,
                    item.field,
                    canBook = false,
                    canDeleteReviews = true
                )
            )
        },
        onApproveClick = { item ->
            confirm("Approve field", "\"${item.field.name}\" will be visible to customers.", "Approve") {
                viewModel.setStatus(item.field, FieldStatus.ACTIVE)
            }
        },
        onRejectClick = { item ->
            confirm("Reject field", "\"${item.field.name}\" will be hidden from customers.", "Reject") {
                viewModel.setStatus(item.field, FieldStatus.REJECTED)
            }
        }
    )

    override fun showCounts(items: List<AdminField>) {
        findViewById<TextView>(R.id.tvAdminFieldsCount).text = "${items.size} registered fields"
    }
}
