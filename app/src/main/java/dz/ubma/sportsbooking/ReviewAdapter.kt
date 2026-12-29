package dz.ubma.sportsbooking

import android.text.format.DateUtils
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import dz.ubma.sportsbooking.data.model.Review

/** Reviews of a field. [onDeleteClick] is null when the user is not an admin. */
class ReviewAdapter(
    private val onDeleteClick: ((Review) -> Unit)?
) : ListAdapter<Review, ReviewAdapter.ReviewViewHolder>(DIFF) {

    class ReviewViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvName: TextView = view.findViewById(R.id.tvReviewName)
        val tvTime: TextView = view.findViewById(R.id.tvReviewTime)
        val tvStars: TextView = view.findViewById(R.id.tvReviewStars)
        val tvComment: TextView = view.findViewById(R.id.tvReviewComment)
        val tvDelete: TextView = view.findViewById(R.id.tvReviewDelete)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ReviewViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_review, parent, false)
        return ReviewViewHolder(view)
    }

    override fun onBindViewHolder(holder: ReviewViewHolder, position: Int) {
        val review = getItem(position)

        holder.tvName.text = review.customerName
        holder.tvStars.text = ReviewFormat.stars(review.rating)
        holder.tvTime.text = review.createdAt?.let {
            DateUtils.getRelativeTimeSpanString(
                it.toDate().time, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS
            )
        } ?: ""

        holder.tvComment.text = review.comment
        holder.tvComment.visibility = if (review.comment.isBlank()) View.GONE else View.VISIBLE

        holder.tvDelete.visibility = if (onDeleteClick == null) View.GONE else View.VISIBLE
        holder.tvDelete.setOnClickListener { onDeleteClick?.invoke(review) }
    }

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<Review>() {
            override fun areItemsTheSame(oldItem: Review, newItem: Review) =
                oldItem.id == newItem.id

            override fun areContentsTheSame(oldItem: Review, newItem: Review) =
                oldItem == newItem
        }
    }
}
