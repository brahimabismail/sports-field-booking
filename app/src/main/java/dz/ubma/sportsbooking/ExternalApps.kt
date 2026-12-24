package dz.ubma.sportsbooking

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.widget.Toast

/** Opens the phone app with the number. The user decides whether to call. */
fun Activity.openDialer(phone: String) {
    openExternal(Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", phone, null)))
}

/** Searches the place in Google Maps, or in the browser if the app is not installed. */
fun Activity.openMap(place: String) {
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
