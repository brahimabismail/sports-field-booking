package dz.ubma.sportsbooking

import android.widget.TextView
import androidx.lifecycle.ViewModelProvider
import com.google.firebase.firestore.FirebaseFirestore
import dz.ubma.sportsbooking.data.model.UserProfile
import dz.ubma.sportsbooking.data.model.UserRole
import dz.ubma.sportsbooking.ui.admin.AdminListViewModel
import dz.ubma.sportsbooking.ui.admin.AdminListViewModelFactory
import dz.ubma.sportsbooking.ui.admin.AdminUsersViewModel

/** The admin sees every account, and can block or unblock users and owners. */
class AdminUsersActivity : AdminListActivity<UserProfile>() {

    private lateinit var viewModel: AdminUsersViewModel

    override val layoutId = R.layout.activity_admin_users
    override val listId = R.id.rvAdminUsers
    override val emptyId = R.id.layoutAdminUsersEmpty
    override val searchId = R.id.etAdminUserSearch

    override val tabs = mapOf(
        R.id.tvAdminFilterAll to null,
        R.id.tvAdminFilterUsers to UserRole.USER,
        R.id.tvAdminFilterOwners to UserRole.OWNER,
        R.id.tvAdminFilterAdmins to UserRole.ADMIN
    )

    override fun createViewModel(): AdminListViewModel<UserProfile> {
        val factory = AdminListViewModelFactory(FirebaseFirestore.getInstance())
        viewModel = ViewModelProvider(this, factory)[AdminUsersViewModel::class.java]
        return viewModel
    }

    override fun createAdapter() = AdminUserAdapter(
        onDetailsClick = { user ->
            showDetails(
                user.fullName,
                listOf(
                    "Email: ${user.email}",
                    "Phone: ${user.phone.ifBlank { "Not added" }}",
                    "Role: ${user.role.uppercase()}",
                    "Status: ${user.status.uppercase()}"
                )
            )
        },
        onBlockClick = { user -> confirmBlock(user) }
    )

    override fun showCounts(items: List<UserProfile>) {
        findViewById<TextView>(R.id.tvAdminUsersCount).text = "${items.size} registered accounts"
    }

    private fun confirmBlock(user: UserProfile) {
        if (user.isBlocked) {
            confirm("Unblock user", "${user.fullName} will be able to use the app again.", "Unblock") {
                viewModel.setBlocked(user, false)
            }
            return
        }

        val fields = if (user.role == UserRole.OWNER) " Their fields will be hidden." else ""
        confirm("Block user", "${user.fullName} will not be able to use the app.$fields", "Block") {
            viewModel.setBlocked(user, true)
        }
    }
}
