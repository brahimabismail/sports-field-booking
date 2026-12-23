package dz.ubma.sportsbooking.data.model

/** Information of a user, from the Firestore "users" collection. */
data class UserProfile(
    val id: String = "",
    val fullName: String = "",
    val email: String = "",
    val phone: String = "",
    val role: String = UserRole.USER,
    val status: String = UserStatus.ACTIVE
) {
    val isBlocked: Boolean
        get() = status == UserStatus.BLOCKED
}

/** Only an admin can change the status. Accounts without a status are active. */
object UserStatus {
    const val ACTIVE = "active"
    const val BLOCKED = "blocked"
}
