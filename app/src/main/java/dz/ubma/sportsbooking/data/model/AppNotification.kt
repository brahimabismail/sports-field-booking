package dz.ubma.sportsbooking.data.model

/** One line of the Notifications screen. */
data class AppNotification(
    val id: String,
    val title: String,
    val text: String,

    // Milliseconds. null = something that still waits for an answer, without a known time
    val time: Long?,
    val isNew: Boolean,
    val target: NotificationTarget
)

/** Screen opened by a click on the notification. */
enum class NotificationTarget {
    MY_BOOKINGS,
    OWNER_BOOKINGS,
    OWNER_FIELDS,
    ADMIN_FIELDS
}
