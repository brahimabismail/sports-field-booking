package dz.ubma.sportsbooking

import android.content.Intent
import dz.ubma.sportsbooking.data.model.Field
import dz.ubma.sportsbooking.data.model.FieldStatus

/** Passes a field from one screen to another. */
fun Intent.putField(field: Field): Intent = apply {
    putExtra("field_id", field.id)
    putExtra("field_name", field.name)
    putExtra("field_location", field.location)
    putExtra("field_capacity", field.capacity)
    putExtra("field_price", field.price)
    putExtra("field_description", field.description)
    putExtra("field_image", field.imageUrl)
    putExtra("field_owner", field.ownerId)
    putExtra("field_open_hour", field.openHour)
    putExtra("field_close_hour", field.closeHour)
    putExtra("field_status", field.status)
    putExtra("field_rating_sum", field.ratingSum)
    putExtra("field_rating_count", field.ratingCount)
    field.latitude?.let { putExtra("field_latitude", it) }
    field.longitude?.let { putExtra("field_longitude", it) }
}

fun Intent.getField(): Field = Field(
    id = getStringExtra("field_id").orEmpty(),
    name = getStringExtra("field_name").orEmpty(),
    location = getStringExtra("field_location").orEmpty(),
    price = getLongExtra("field_price", 0L),
    description = getStringExtra("field_description").orEmpty(),
    imageUrl = getStringExtra("field_image").orEmpty(),
    capacity = getLongExtra("field_capacity", 0L),
    ownerId = getStringExtra("field_owner").orEmpty(),
    openHour = getLongExtra("field_open_hour", Field.DEFAULT_OPEN_HOUR),
    closeHour = getLongExtra("field_close_hour", Field.DEFAULT_CLOSE_HOUR),
    status = getStringExtra("field_status") ?: FieldStatus.ACTIVE,
    ratingSum = getLongExtra("field_rating_sum", 0L),
    ratingCount = getLongExtra("field_rating_count", 0L),
    latitude = getOptionalDouble("field_latitude"),
    longitude = getOptionalDouble("field_longitude")
)

private fun Intent.getOptionalDouble(name: String): Double? =
    if (hasExtra(name)) getDoubleExtra(name, 0.0) else null
