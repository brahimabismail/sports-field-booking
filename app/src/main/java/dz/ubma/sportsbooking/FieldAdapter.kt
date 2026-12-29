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

class FieldAdapter(
    private val onDetailsClick: (Field) -> Unit
) : ListAdapter<Field, FieldAdapter.FieldViewHolder>(DIFF) {

    class FieldViewHolder(view: View) : RecyclerView.ViewHolder(view) {

        val ivField: ImageView = view.findViewById(R.id.ivField)
        val tvName: TextView = view.findViewById(R.id.tvFieldName)
        val tvRating: TextView = view.findViewById(R.id.tvFieldRating)
        val tvLocation: TextView = view.findViewById(R.id.tvFieldLocation)
        val tvType: TextView = view.findViewById(R.id.tvFieldType)
        val tvPrice: TextView = view.findViewById(R.id.tvFieldPrice)
        val btnDetails: Button = view.findViewById(R.id.btnDetails)
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): FieldViewHolder {

        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_field, parent, false)

        return FieldViewHolder(view)
    }

    override fun onBindViewHolder(
        holder: FieldViewHolder,
        position: Int
    ) {

        val field = getItem(position)

        holder.tvName.text = field.name
        holder.tvRating.text = ReviewFormat.average(field)
        holder.tvLocation.text = "📍 ${field.location}"
        holder.tvPrice.text = "${field.price} DA / hour"

        holder.tvType.text = if (field.capacity > 0) {
            "${field.capacity} vs ${field.capacity} • Available"
        } else {
            "Available"
        }

        val green = ColorDrawable(holder.itemView.context.getColor(R.color.background_elevated))

        Glide.with(holder.itemView)
            .load(field.imageUrl.ifBlank { null })
            .placeholder(green)
            .error(green)
            .centerCrop()
            .into(holder.ivField)

        holder.btnDetails.setOnClickListener {
            onDetailsClick(field)
        }
    }

    companion object {

        private val DIFF = object : DiffUtil.ItemCallback<Field>() {

            override fun areItemsTheSame(
                oldItem: Field,
                newItem: Field
            ): Boolean {
                return oldItem.id == newItem.id
            }

            override fun areContentsTheSame(
                oldItem: Field,
                newItem: Field
            ): Boolean {
                return oldItem == newItem
            }
        }
    }
}
