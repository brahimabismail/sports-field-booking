package dz.ubma.sportsbooking

import dz.ubma.sportsbooking.data.model.Field
import java.util.Locale

/** Texts of the ratings. */
object ReviewFormat {

    /** 4 -> "★★★★☆" */
    fun stars(rating: Long): String {
        val full = rating.toInt().coerceIn(0, 5)
        return "★".repeat(full) + "☆".repeat(5 - full)
    }

    /** "★ 4.5 (12)", or "No reviews yet" */
    fun average(sum: Long, count: Long): String =
        if (count <= 0) {
            "No reviews yet"
        } else {
            String.format(Locale.US, "★ %.1f (%d)", sum.toDouble() / count, count)
        }

    fun average(field: Field): String = average(field.ratingSum, field.ratingCount)

    /** "Ahmed Benali" -> "Ahmed" (same rule in firestore.rules) */
    fun firstName(fullName: String): String = fullName.split(" ")[0]
}
