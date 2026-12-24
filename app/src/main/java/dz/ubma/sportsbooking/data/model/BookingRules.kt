package dz.ubma.sportsbooking.data.model

/**
 * Rules of the booking hours, without Android or Firebase, so they can be tested alone
 * (see BookingRulesTest). The same limits are checked by firestore.rules.
 */
object BookingRules {

    const val MAX_DURATION = 3

    /**
     * Hours at which a booking can start.
     * [firstHour] is used for today: the hours before it have already started.
     */
    fun freeStartHours(
        openHour: Int,
        closeHour: Int,
        takenHours: Set<Int>,
        firstHour: Int = 0
    ): List<Int> = (openHour until closeHour).filter { it >= firstHour && it !in takenHours }

    /** Durations that fit before the next booked hour and before closing. */
    fun possibleDurations(startHour: Int, closeHour: Int, takenHours: Set<Int>): List<Int> =
        (1..MAX_DURATION).takeWhile { duration ->
            val lastHour = startHour + duration - 1
            lastHour < closeHour && lastHour !in takenHours
        }
}
