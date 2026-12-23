package dz.ubma.sportsbooking.data.model

/** Personal information of the signed-in user, from the Firestore "users" collection. */
data class UserProfile(
    val fullName: String = "",
    val email: String = "",
    val phone: String = "",
    val role: String = UserRole.USER
)
