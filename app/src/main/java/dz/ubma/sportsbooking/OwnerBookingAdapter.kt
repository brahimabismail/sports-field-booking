package dz.ubma.sportsbooking

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import dz.ubma.sportsbooking.data.model.Booking
import dz.ubma.sportsbooking.data.model.BookingStatus
import dz.ubma.sportsbooking.data.model.canBeCancelled
import dz.ubma.sportsbooking.data.model.shownStatus

/** Booking requests received by a field owner. */
class OwnerBookingAdapter(
    private val onAcceptClick: (Booking) -> Unit,
    private val onRejectClick: (Booking) -> Unit,
    private val onCallClick: (String) -> Unit,
    private val onCancelClick: (Booking) -> Unit
) : ListAdapter<Booking, OwnerBookingAdapter.OwnerBookingViewHolder>(DIFF) {

    private var phones: Map<String, String> = emptyMap()

    class OwnerBookingViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvCustomer: TextView = view.findViewById(R.id.tvOwnerBookingCustomerName)
        val tvEmail: TextView = view.findViewById(R.id.tvOwnerBookingCustomerEmail)
        val tvField: TextView = view.findViewById(R.id.tvOwnerBookingFieldName)
        val tvDateTime: TextView = view.findViewById(R.id.tvOwnerBookingDateTime)
        val tvDuration: TextView = view.findViewById(R.id.tvOwnerBookingDuration)
        val tvPrice: TextView = view.findViewById(R.id.tvOwnerBookingPrice)
        val tvStatus: TextView = view.findViewById(R.id.tvOwnerBookingStatus)
        val layoutActions: View = view.findViewById(R.id.layoutOwnerBookingActions)
        val btnCall: Button = view.findViewById(R.id.btnCallCustomer)
        val btnCancel: Button = view.findViewById(R.id.btnCancelOwnerBooking)
        val btnAccept: Button = view.findViewById(R.id.btnAcceptOwnerBooking)
        val btnReject: Button = view.findViewById(R.id.btnRejectOwnerBooking)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): OwnerBookingViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_owner_booking, parent, false)
        return OwnerBookingViewHolder(view)
    }

    override fun onBindViewHolder(holder: OwnerBookingViewHolder, position: Int) {
        val booking = getItem(position)

        holder.tvCustomer.text = booking.customerName
        holder.tvEmail.text = booking.customerEmail
        holder.tvField.text = booking.fieldName
        holder.tvDateTime.text = BookingFormat.dateTime(booking)
        holder.tvDuration.text = "Duration: ${BookingFormat.duration(booking.durationHours)}"
        holder.tvPrice.text = "${booking.totalPrice} DA"

        holder.tvStatus.text = booking.shownStatus
        holder.tvStatus.setTextColor(
            holder.itemView.context.getColor(BookingFormat.statusColor(booking.shownStatus))
        )

        // Only a pending request can be answered
        holder.layoutActions.visibility =
            if (booking.shownStatus == BookingStatus.PENDING) View.VISIBLE else View.GONE
        holder.btnAccept.setOnClickListener { onAcceptClick(booking) }
        holder.btnReject.setOnClickListener { onRejectClick(booking) }

        val canCancel = booking.status == BookingStatus.CONFIRMED && booking.canBeCancelled()
        holder.btnCancel.visibility = if (canCancel) View.VISIBLE else View.GONE
        holder.btnCancel.setOnClickListener { onCancelClick(booking) }

        // Known only for an accepted booking, if the other person added a phone number
        val phone = phones[booking.id]
        holder.btnCall.visibility = if (phone != null) View.VISIBLE else View.GONE
        holder.btnCall.setOnClickListener { phone?.let(onCallClick) }
    }

    /** Booking id -> phone number of the other person. */
    fun setPhones(phones: Map<String, String>) {
        this.phones = phones
        notifyDataSetChanged()
    }

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<Booking>() {
            override fun areItemsTheSame(oldItem: Booking, newItem: Booking) =
                oldItem.id == newItem.id

            override fun areContentsTheSame(oldItem: Booking, newItem: Booking) =
                oldItem == newItem
        }
    }
}
