
package dz.ubma.sportsbooking

import android.util.Log
import com.google.firebase.firestore.FirebaseFirestore

object SampleData {

    private const val TAG = "FIELDS_SEED"

    fun seedFieldsIfEmpty(db: FirebaseFirestore) {
        Log.d(TAG, "Sample data seeding is currently disabled.")
    }
}
