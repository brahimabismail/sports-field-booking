package dz.ubma.sportsbooking

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import dz.ubma.sportsbooking.data.model.Field

/** Opens the phone app with the number. The user decides whether to call. */
fun Activity.openDialer(phone: String) {
    openExternal(Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", phone, null)))
}

/**
 * Opens the field in Google Maps, or in the browser if the app is not installed:
 * the exact point chosen by the owner, otherwise a search with the written location.
 */
fun Activity.openMap(field: Field) {
    val hasPoint = field.latitude != null && field.longitude != null
    val place = if (hasPoint) "${field.latitude},${field.longitude}" else field.location
    val url = "https://www.google.com/maps/search/?api=1&query=${Uri.encode(place)}"
    openExternal(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
}

private fun Activity.openExternal(intent: Intent) {
    try {
        startActivity(intent)
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(this, "No app found on this phone.", Toast.LENGTH_LONG).show()
    }
}
