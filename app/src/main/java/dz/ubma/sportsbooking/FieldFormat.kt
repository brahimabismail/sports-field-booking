package dz.ubma.sportsbooking

import dz.ubma.sportsbooking.data.model.FieldStatus

/** Texts and colors of the field status, for the owner and the admin. */
object FieldFormat {

    fun status(status: String): String = when (status) {
        FieldStatus.PENDING -> "PENDING APPROVAL"
        FieldStatus.REJECTED -> "REJECTED"
        else -> "ACTIVE"
    }

    fun statusColor(status: String): Int = when (status) {
        FieldStatus.PENDING -> R.color.color_primary
        FieldStatus.REJECTED -> R.color.error_color
        else -> R.color.success_color
    }
}
