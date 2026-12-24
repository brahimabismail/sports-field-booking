package dz.ubma.sportsbooking

import android.content.Context
import android.content.Intent
import android.location.Geocoder
import android.os.Bundle
import android.widget.Button
import java.io.File
import java.io.IOException
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker

/**
 * The owner taps the exact place of the field on the map.
 * The map comes from OpenStreetMap: free, without a key.
 */
class PickLocationActivity : ProtectedActivity() {

    private var map: MapView? = null
    private var marker: Marker? = null
    private var selected: GeoPoint? = null
    private lateinit var btnSave: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Authentication guard: nobody signed in -> Login (back stack cleared)
        if (!requireAuthenticated()) return

        // Before the layout: OpenStreetMap requires the name of the app in each request,
        // and the images of the map are kept in the cache of the app.
        val configuration = Configuration.getInstance()
        configuration.setUserAgentValue("FootBook/1.0 ($packageName)")
        configuration.setOsmdroidBasePath(File(cacheDir, "osmdroid"))
        configuration.setOsmdroidTileCache(File(cacheDir, "osmdroid/tiles"))

        setContentView(R.layout.activity_pick_location)

        btnSave = findViewById(R.id.btnSaveLocation)
        btnSave.isEnabled = false
        btnSave.setOnClickListener { returnSelection() }

        val mapView = findViewById<MapView>(R.id.mapPickLocation)
        map = mapView
        mapView.setTileSource(TileSourceFactory.MAPNIK)
        mapView.setMultiTouchControls(true)
        mapView.overlays.add(MapEventsOverlay(object : MapEventsReceiver {
            override fun singleTapConfirmedHelper(p: GeoPoint?): Boolean {
                if (p != null) select(p)
                return true
            }

            override fun longPressHelper(p: GeoPoint?): Boolean = false
        }))

        // The point chosen before a rotation, or the one already saved for the field
        val start = savedInstanceState?.let { point(it) } ?: intent.extras?.let { point(it) }

        if (start != null) {
            showPlace(start, 17.0)
            select(start)
        } else {
            showPlace(GeoPoint(35.5, 4.0), 6.0) // North of Algeria
            searchTypedLocation(intent.getStringExtra(EXTRA_LOCATION).orEmpty())
        }
    }

    private fun showPlace(point: GeoPoint, zoom: Double) {
        map?.controller?.setZoom(zoom)
        map?.controller?.setCenter(point)
    }

    private fun select(point: GeoPoint) {
        val mapView = map ?: return
        selected = point

        val current = marker ?: Marker(mapView).also {
            it.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
            it.setOnMarkerClickListener { _, _ -> true } // No info bubble
            mapView.overlays.add(it)
            marker = it
        }
        current.position = point
        mapView.invalidate()

        btnSave.isEnabled = true
    }

    /** Moves the map near the location typed in the form. The owner still has to tap. */
    @Suppress("DEPRECATION")
    private fun searchTypedLocation(text: String) {
        if (text.isBlank() || !Geocoder.isPresent()) return

        // The search uses the network: never on the main thread
        Thread {
            val address = try {
                Geocoder(applicationContext).getFromLocationName(text, 1)?.firstOrNull()
            } catch (e: IOException) {
                null
            }

            runOnUiThread {
                if (address != null && selected == null && !isDestroyed) {
                    showPlace(GeoPoint(address.latitude, address.longitude), 14.0)
                }
            }
        }.start()
    }

    private fun returnSelection() {
        val point = selected ?: return

        setResult(
            RESULT_OK,
            Intent()
                .putExtra(EXTRA_LATITUDE, point.latitude)
                .putExtra(EXTRA_LONGITUDE, point.longitude)
        )
        finish()
    }

    override fun onResume() {
        super.onResume()
        map?.onResume()
    }

    override fun onPause() {
        map?.onPause()
        super.onPause()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        selected?.let {
            outState.putDouble(EXTRA_LATITUDE, it.latitude)
            outState.putDouble(EXTRA_LONGITUDE, it.longitude)
        }
    }

    private fun point(bundle: Bundle): GeoPoint? {
        if (!bundle.containsKey(EXTRA_LATITUDE)) return null
        return GeoPoint(bundle.getDouble(EXTRA_LATITUDE), bundle.getDouble(EXTRA_LONGITUDE))
    }

    companion object {
        const val EXTRA_LATITUDE = "latitude"
        const val EXTRA_LONGITUDE = "longitude"
        private const val EXTRA_LOCATION = "location"

        fun newIntent(
            context: Context,
            typedLocation: String,
            latitude: Double?,
            longitude: Double?
        ): Intent = Intent(context, PickLocationActivity::class.java).apply {
            putExtra(EXTRA_LOCATION, typedLocation)

            if (latitude != null && longitude != null) {
                putExtra(EXTRA_LATITUDE, latitude)
                putExtra(EXTRA_LONGITUDE, longitude)
            }
        }
    }
}
