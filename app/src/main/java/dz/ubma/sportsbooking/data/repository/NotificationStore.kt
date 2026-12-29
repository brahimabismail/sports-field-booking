package dz.ubma.sportsbooking.data.repository

import android.content.Context

/** Remembers, on this phone, the newest notification that each user has already seen. */
class NotificationStore(context: Context) {

    private val preferences = context.applicationContext
        .getSharedPreferences("notifications", Context.MODE_PRIVATE)

    fun lastSeen(userId: String): Long = preferences.getLong(key(userId), 0L)

    fun saveLastSeen(userId: String, time: Long) {
        if (time > lastSeen(userId)) {
            preferences.edit().putLong(key(userId), time).apply()
        }
    }

    private fun key(userId: String) = "last_seen_$userId"
}
