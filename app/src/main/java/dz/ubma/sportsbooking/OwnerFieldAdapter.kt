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
import dz.ubma.sportsbooking.data.model.Field

/** Adapter for the owner's own fields on the Owner dashboard. */
class OwnerFieldAdapter(
    private val onEditClick: (Field) -> Unit,
    private val onDeleteClick: (Field) -> Unit,
    private val onFieldClick: (Field) -> Unit
) : ListAdapter<Field, OwnerFieldAdapter.OwnerFieldViewHolder>(DIFF) {

    class OwnerFieldViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val ivField: ImageView = view.findViewById(R.id.ivOwnerField)
        val tvName: TextView = view.findViewById(R.id.tvOwnerFieldName)
        val tvRating: TextView = view.findViewById(R.id.tvOwnerFieldRating)
        val tvLocation: TextView = view.findViewById(R.id.tvOwnerFieldLocation)
        val tvCapacity: TextView = view.findViewById(R.id.tvOwnerFieldCapacity)
        val tvPrice: TextView = view.findViewById(R.id.tvOwnerFieldPrice)
        val tvStatus: TextView = view.findViewById(R.id.tvOwnerFieldStatus)
        val btnEdit: Button = view.findViewById(R.id.btnEditOwnerField)
        val btnDelete: Button = view.findViewById(R.id.btnDeleteOwnerField)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): OwnerFieldViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_owner_field, parent, false)
        return OwnerFieldViewHolder(view)
    }

    override fun onBindViewHolder(holder: OwnerFieldViewHolder, position: Int) {
        val field = getItem(position)

        holder.tvName.text = field.name
        holder.tvRating.text = ReviewFormat.average(field)
        holder.itemView.setOnClickListener { onFieldClick(field) }
        holder.tvLocation.text = "📍 ${field.location}"
        holder.tvCapacity.text = "${field.capacity} vs ${field.capacity}"
        holder.tvPrice.text = "${field.price} DA / hour"

        holder.tvStatus.text = FieldFormat.status(field.status)
        holder.tvStatus.setTextColor(
            holder.itemView.context.getColor(FieldFormat.statusColor(field.status))
        )

        val placeholder = ColorDrawable(holder.itemView.context.getColor(R.color.background_elevated))
        Glide.with(holder.itemView)
            .load(field.imageUrl.ifBlank { null })
            .placeholder(placeholder)
            .error(placeholder)
            .centerCrop()
            .into(holder.ivField)

        holder.btnEdit.setOnClickListener { onEditClick(field) }
        holder.btnDelete.setOnClickListener { onDeleteClick(field) }
    }

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<Field>() {
            override fun areItemsTheSame(oldItem: Field, newItem: Field) =
                oldItem.id == newItem.id

            override fun areContentsTheSame(oldItem: Field, newItem: Field) =
                oldItem == newItem
        }
    }
}
