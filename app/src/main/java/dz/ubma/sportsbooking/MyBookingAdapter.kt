package dz.ubma.sportsbooking

import android.graphics.drawable.ColorDrawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import dz.ubma.sportsbooking.data.model.Booking
import dz.ubma.sportsbooking.data.model.canBeCancelled
import dz.ubma.sportsbooking.data.model.canBeReviewed
import dz.ubma.sportsbooking.data.model.isCancelledByOwner
import dz.ubma.sportsbooking.data.model.ownerReason
import dz.ubma.sportsbooking.data.model.shownStatus

/** The bookings of the signed-in customer. */
class MyBookingAdapter(
    private val onCancelClick: (Booking) -> Unit,
    private val onCallClick: (String) -> Unit,
    private val onRateClick: (Booking) -> Unit
) : ListAdapter<Booking, MyBookingAdapter.MyBookingViewHolder>(DIFF) {

    private var phones: Map<String, String> = emptyMap()

    class MyBookingViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val ivField: ImageView = view.findViewById(R.id.ivItemBookingFieldImage)
        val tvField: TextView = view.findViewById(R.id.tvItemBookingFieldName)
        val tvLocation: TextView = view.findViewById(R.id.tvItemBookingLocation)
        val tvStatus: TextView = view.findViewById(R.id.tvItemBookingStatus)
        val tvDate: TextView = view.findViewById(R.id.tvItemBookingDate)
        val tvTime: TextView = view.findViewById(R.id.tvItemBookingTime)
        val tvDuration: TextView = view.findViewById(R.id.tvItemBookingDuration)
        val tvPrice: TextView = view.findViewById(R.id.tvItemBookingTotalPrice)
        val tvReason: TextView = view.findViewById(R.id.tvItemBookingReason)
        val btnCall: Button = view.findViewById(R.id.btnCallOwner)
        val btnRate: Button = view.findViewById(R.id.btnRateField)
        val btnCancel: Button = view.findViewById(R.id.btnCancelBooking)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MyBookingViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_booking, parent, false)
        return MyBookingViewHolder(view)
    }

    override fun onBindViewHolder(holder: MyBookingViewHolder, position: Int) {
        val booking = getItem(position)
        val context = holder.itemView.context

        holder.tvField.text = booking.fieldName
        holder.tvLocation.text = "📍 ${booking.fieldLocation}"
        holder.tvStatus.text = booking.shownStatus
        holder.tvStatus.setTextColor(context.getColor(BookingFormat.statusColor(booking.shownStatus)))
        holder.tvDate.text = BookingFormat.date(booking.bookingDate)
        holder.tvTime.text = "${booking.startTime} - ${booking.endTime}"
        holder.tvDuration.text = "Duration: ${BookingFormat.duration(booking.durationHours)}"
        holder.tvPrice.text = "${booking.totalPrice} DA"

        val placeholder = ColorDrawable(context.getColor(R.color.background_elevated))
        Glide.with(holder.itemView)
            .load(booking.fieldImageUrl.ifBlank { null })
            .placeholder(placeholder)
            .error(placeholder)
            .centerCrop()
            .into(holder.ivField)

        holder.btnCancel.visibility = if (booking.canBeCancelled()) View.VISIBLE else View.GONE
        holder.btnCancel.setOnClickListener { onCancelClick(booking) }

        holder.btnRate.visibility = if (booking.canBeReviewed()) View.VISIBLE else View.GONE
        holder.btnRate.setOnClickListener { onRateClick(booking) }

        val reason = booking.ownerReason
        holder.tvReason.visibility = if (reason.isBlank()) View.GONE else View.VISIBLE
        holder.tvReason.text = if (booking.isCancelledByOwner()) {
            "Cancelled by the owner: $reason"
        } else {
            "Reason: $reason"
        }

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
