package dz.ubma.sportsbooking

import android.text.format.DateUtils
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import dz.ubma.sportsbooking.data.model.AppNotification

class NotificationAdapter(
    private val onClick: (AppNotification) -> Unit
) : ListAdapter<AppNotification, NotificationAdapter.NotificationViewHolder>(DIFF) {

    class NotificationViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val viewNew: View = view.findViewById(R.id.viewNotificationNew)
        val tvTitle: TextView = view.findViewById(R.id.tvNotificationTitle)
        val tvText: TextView = view.findViewById(R.id.tvNotificationText)
        val tvTime: TextView = view.findViewById(R.id.tvNotificationTime)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): NotificationViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_notification, parent, false)
        return NotificationViewHolder(view)
    }

    override fun onBindViewHolder(holder: NotificationViewHolder, position: Int) {
        val notification = getItem(position)

        holder.tvTitle.text = notification.title
        holder.tvText.text = notification.text
        holder.viewNew.visibility = if (notification.isNew) View.VISIBLE else View.INVISIBLE

        // "5 minutes ago", "Yesterday"...
        holder.tvTime.text = notification.time?.let {
            DateUtils.getRelativeTimeSpanString(
                it, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS
            )
        } ?: "Waiting for your answer"

        holder.itemView.setOnClickListener { onClick(notification) }
    }

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<AppNotification>() {
            override fun areItemsTheSame(oldItem: AppNotification, newItem: AppNotification) =
                oldItem.id == newItem.id

            override fun areContentsTheSame(oldItem: AppNotification, newItem: AppNotification) =
                oldItem == newItem
        }
    }
}
