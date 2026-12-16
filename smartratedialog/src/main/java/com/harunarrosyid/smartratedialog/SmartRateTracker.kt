package com.harunarrosyid.smartratedialog

import android.content.Context

/**
 * Tracks user engagement actions, snooze cooldowns, dismissal caps, and completion status
 * so host apps do not need to reimplement frequency control.
 */
class SmartRateTracker(
    private val store: KeyValueStore,
    private val clock: () -> Long = { System.currentTimeMillis() }
) {

    constructor(
        context: Context,
        prefsName: String = DEFAULT_PREFS_NAME,
        clock: () -> Long = { System.currentTimeMillis() }
    ) : this(
        store = SharedPreferencesStore(
            context.applicationContext.getSharedPreferences(prefsName, Context.MODE_PRIVATE)
        ),
        clock = clock
    )

    @Synchronized
    fun incrementActionCount(step: Int = 1): Int {
        if (step <= 0) return getActionCount()
        val updated = (getActionCount().toLong() + step.toLong())
            .coerceAtMost(Int.MAX_VALUE.toLong())
            .toInt()
        store.putInt(KEY_ACTION_COUNT, updated)
        return updated
    }

    fun shouldShow(
        minActions: Int = DEFAULT_MIN_ACTIONS,
        snoozeDays: Int = DEFAULT_SNOOZE_DAYS,
        maxDismissals: Int = DEFAULT_MAX_DISMISSALS
    ): Boolean {
        if (hasRated()) return false

        val effectiveMinActions = minActions.coerceAtLeast(0)
        val effectiveSnoozeDays = snoozeDays.coerceAtLeast(0)
        val effectiveMaxDismissals = maxDismissals.coerceAtLeast(0)

        if (getDismissalCount() >= effectiveMaxDismissals) return false
        if (getActionCount() < effectiveMinActions) return false

        val lastDismissalMs = getLastDismissalTimestampMs()
        if (lastDismissalMs > 0L && effectiveSnoozeDays > 0) {
            val snoozeMillis = effectiveSnoozeDays.toLong() * MILLIS_PER_DAY
            val elapsedMillis = clock() - lastDismissalMs
            if (elapsedMillis < snoozeMillis) return false
        }

        return true
    }

    @Synchronized
    fun recordDismissal(): Int {
        val updated = (getDismissalCount().toLong() + 1L)
            .coerceAtMost(Int.MAX_VALUE.toLong())
            .toInt()
        store.putInt(KEY_DISMISSAL_COUNT, updated)
        store.putLong(KEY_LAST_DISMISSAL_MS, clock())
        return updated
    }

    @Synchronized
    fun markRated() {
        store.putBoolean(KEY_HAS_RATED, true)
    }

    @Synchronized
    fun reset() {
        store.clear()
    }

    fun getActionCount(): Int = store.getInt(KEY_ACTION_COUNT, 0)

    fun getDismissalCount(): Int = store.getInt(KEY_DISMISSAL_COUNT, 0)

    fun getLastDismissalTimestampMs(): Long = store.getLong(KEY_LAST_DISMISSAL_MS, 0L)

    fun hasRated(): Boolean = store.getBoolean(KEY_HAS_RATED, false)

    companion object {
        const val DEFAULT_PREFS_NAME = "smart_rate_dialog_prefs"
        const val DEFAULT_MIN_ACTIONS = 2
        const val DEFAULT_SNOOZE_DAYS = 3
        const val DEFAULT_MAX_DISMISSALS = 3
        const val MILLIS_PER_DAY = 86_400_000L

        private const val KEY_ACTION_COUNT = "srd_action_count"
        private const val KEY_DISMISSAL_COUNT = "srd_dismissal_count"
        private const val KEY_LAST_DISMISSAL_MS = "srd_last_dismissal_ms"
        private const val KEY_HAS_RATED = "srd_has_rated"
    }
}
