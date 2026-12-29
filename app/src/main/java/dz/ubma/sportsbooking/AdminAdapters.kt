package dz.ubma.sportsbooking

import android.graphics.drawable.ColorDrawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import dz.ubma.sportsbooking.data.model.FieldStatus
import dz.ubma.sportsbooking.data.model.UserProfile
import dz.ubma.sportsbooking.data.model.UserRole
import dz.ubma.sportsbooking.data.model.shownStatus
import dz.ubma.sportsbooking.ui.admin.AdminBooking
import dz.ubma.sportsbooking.ui.admin.AdminField

private fun inflate(parent: ViewGroup, layoutId: Int): View =
    LayoutInflater.from(parent.context).inflate(layoutId, parent, false)

private fun visibleIf(condition: Boolean): Int = if (condition) View.VISIBLE else View.GONE

class AdminUserAdapter(
    private val onDetailsClick: (UserProfile) -> Unit,
    private val onBlockClick: (UserProfile) -> Unit
) : ListAdapter<UserProfile, AdminUserAdapter.UserViewHolder>(DIFF) {

    class UserViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvAvatar: TextView = view.findViewById(R.id.tvAdminUserAvatar)
        val tvName: TextView = view.findViewById(R.id.tvAdminUserName)
        val tvEmail: TextView = view.findViewById(R.id.tvAdminUserEmail)
        val tvRole: TextView = view.findViewById(R.id.tvAdminUserRole)
        val tvStatus: TextView = view.findViewById(R.id.tvAdminUserStatus)
        val btnDetails: View = view.findViewById(R.id.btnAdminViewUser)
        val btnBlock: TextView = view.findViewById(R.id.btnAdminBlockUser)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        UserViewHolder(inflate(parent, R.layout.item_admin_user))

    override fun onBindViewHolder(holder: UserViewHolder, position: Int) {
        val user = getItem(position)
        val context = holder.itemView.context

        holder.tvAvatar.text = user.fullName.take(1).uppercase().ifEmpty { "U" }
        holder.tvName.text = user.fullName
        holder.tvEmail.text = user.email
        holder.tvRole.text = user.role.uppercase()
        holder.tvStatus.text = user.status.uppercase()
        holder.tvStatus.setTextColor(
            context.getColor(if (user.isBlocked) R.color.error_color else R.color.success_color)
        )

        // Admins cannot be blocked (see firestore.rules)
        holder.btnBlock.visibility = visibleIf(user.role != UserRole.ADMIN)
        holder.btnBlock.text = if (user.isBlocked) "UNBLOCK USER" else "BLOCK USER"

        holder.btnDetails.setOnClickListener { onDetailsClick(user) }
        holder.btnBlock.setOnClickListener { onBlockClick(user) }
    }

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<UserProfile>() {
            override fun areItemsTheSame(oldItem: UserProfile, newItem: UserProfile) =
                oldItem.id == newItem.id

            override fun areContentsTheSame(oldItem: UserProfile, newItem: UserProfile) =
                oldItem == newItem
        }
    }
}

class AdminFieldAdapter(
    private val onDetailsClick: (AdminField) -> Unit,
    private val onApproveClick: (AdminField) -> Unit,
    private val onRejectClick: (AdminField) -> Unit
) : ListAdapter<AdminField, AdminFieldAdapter.FieldViewHolder>(DIFF) {

    class FieldViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val ivField: ImageView = view.findViewById(R.id.ivAdminFieldImage)
        val tvName: TextView = view.findViewById(R.id.tvAdminFieldName)
        val tvLocation: TextView = view.findViewById(R.id.tvAdminFieldLocation)
        val tvPrice: TextView = view.findViewById(R.id.tvAdminFieldPrice)
        val tvOwner: TextView = view.findViewById(R.id.tvAdminFieldOwner)
        val tvStatus: TextView = view.findViewById(R.id.tvAdminFieldStatus)
        val btnDetails: View = view.findViewById(R.id.btnAdminViewField)
        val btnApprove: View = view.findViewById(R.id.btnAdminApproveField)
        val btnReject: View = view.findViewById(R.id.btnAdminRejectField)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        FieldViewHolder(inflate(parent, R.layout.item_admin_field))

    override fun onBindViewHolder(holder: FieldViewHolder, position: Int) {
        val item = getItem(position)
        val field = item.field
        val context = holder.itemView.context

        holder.tvName.text = field.name
        holder.tvLocation.text = field.location
        holder.tvPrice.text = "${field.price} DA / h"
        holder.tvOwner.text =
            if (field.ownerBlocked) "Owner: ${item.ownerName} (BLOCKED)" else "Owner: ${item.ownerName}"
        holder.tvStatus.text = FieldFormat.status(field.status)
        holder.tvStatus.setTextColor(context.getColor(FieldFormat.statusColor(field.status)))

        val placeholder = ColorDrawable(context.getColor(R.color.background_elevated))
        Glide.with(holder.itemView)
            .load(field.imageUrl.ifBlank { null })
            .placeholder(placeholder)
            .error(placeholder)
            .centerCrop()
            .into(holder.ivField)

        holder.btnApprove.visibility = visibleIf(field.status != FieldStatus.ACTIVE)
        holder.btnReject.visibility = visibleIf(field.status != FieldStatus.REJECTED)

        holder.btnDetails.setOnClickListener { onDetailsClick(item) }
        holder.btnApprove.setOnClickListener { onApproveClick(item) }
        holder.btnReject.setOnClickListener { onRejectClick(item) }
    }

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<AdminField>() {
            override fun areItemsTheSame(oldItem: AdminField, newItem: AdminField) =
                oldItem.field.id == newItem.field.id

            override fun areContentsTheSame(oldItem: AdminField, newItem: AdminField) =
                oldItem == newItem
        }
    }
}

class AdminBookingAdapter(
    private val onDetailsClick: (AdminBooking) -> Unit
) : ListAdapter<AdminBooking, AdminBookingAdapter.BookingViewHolder>(DIFF) {

    class BookingViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvCustomer: TextView = view.findViewById(R.id.tvAdminBookingCustomerName)
        val tvEmail: TextView = view.findViewById(R.id.tvAdminBookingCustomerEmail)
        val tvStatus: TextView = view.findViewById(R.id.tvAdminBookingStatus)
        val tvField: TextView = view.findViewById(R.id.tvAdminBookingFieldName)
        val tvOwner: TextView = view.findViewById(R.id.tvAdminBookingOwnerName)
        val tvDateTime: TextView = view.findViewById(R.id.tvAdminBookingDateTime)
        val tvDuration: TextView = view.findViewById(R.id.tvAdminBookingDuration)
        val tvPrice: TextView = view.findViewById(R.id.tvAdminBookingPrice)
        val btnDetails: View = view.findViewById(R.id.btnAdminViewBooking)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        BookingViewHolder(inflate(parent, R.layout.item_admin_booking))

    override fun onBindViewHolder(holder: BookingViewHolder, position: Int) {
        val item = getItem(position)
        val booking = item.booking

        holder.tvCustomer.text = booking.customerName
        holder.tvEmail.text = booking.customerEmail
        holder.tvStatus.text = booking.shownStatus
        holder.tvStatus.setTextColor(
            holder.itemView.context.getColor(BookingFormat.statusColor(booking.shownStatus))
        )
        holder.tvField.text = booking.fieldName
        holder.tvOwner.text = "Owner: ${item.ownerName}"
        holder.tvDateTime.text = "${BookingFormat.date(booking.bookingDate)} - ${booking.startTime}"
        holder.tvDuration.text = BookingFormat.duration(booking.durationHours)
        holder.tvPrice.text = "${booking.totalPrice} DA"

        holder.btnDetails.setOnClickListener { onDetailsClick(item) }
    }

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<AdminBooking>() {
            override fun areItemsTheSame(oldItem: AdminBooking, newItem: AdminBooking) =
                oldItem.booking.id == newItem.booking.id

            override fun areContentsTheSame(oldItem: AdminBooking, newItem: AdminBooking) =
                oldItem == newItem
        }
    }
}
