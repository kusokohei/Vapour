package app.vapour.android.domain.plan

/** DataStore keys and codec for the small Watch Plan preferences. */
object PlanStateCodec {
    const val KEY_DAILY_GOAL = "plan.daily_goal"
    const val KEY_SKIPPED_DATE = "plan.skipped_date"
    const val KEY_SKIPPED_IDS = "plan.skipped_ids"
    const val KEY_DISMISSED_DROP_IDS = "plan.dismissed_drop_ids"

    fun decodeIds(raw: String?): Set<Long> =
        raw?.split(',')?.mapNotNull { it.trim().toLongOrNull() }?.toSet() ?: emptySet()

    fun encodeIds(ids: Set<Long>): String = ids.sorted().joinToString(",")
}
