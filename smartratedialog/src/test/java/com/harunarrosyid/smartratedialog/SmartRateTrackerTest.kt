package com.harunarrosyid.smartratedialog

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class SmartRateTrackerTest {

    private class FakeKeyValueStore : KeyValueStore {
        private val data = mutableMapOf<String, Any>()

        override fun getInt(key: String, defaultValue: Int): Int =
            (data[key] as? Int) ?: defaultValue

        override fun putInt(key: String, value: Int) {
            data[key] = value
        }

        override fun getLong(key: String, defaultValue: Long): Long =
            (data[key] as? Long) ?: defaultValue

        override fun putLong(key: String, value: Long) {
            data[key] = value
        }

        override fun getBoolean(key: String, defaultValue: Boolean): Boolean =
            (data[key] as? Boolean) ?: defaultValue

        override fun putBoolean(key: String, value: Boolean) {
            data[key] = value
        }

        override fun clear() {
            data.clear()
        }
    }

    private var nowMs: Long = 1_700_000_000_000L
    private lateinit var store: FakeKeyValueStore
    private lateinit var tracker: SmartRateTracker

    @Before
    fun setUp() {
        nowMs = 1_700_000_000_000L
        store = FakeKeyValueStore()
        tracker = SmartRateTracker(store = store, clock = { nowMs })
    }

    @Test
    fun initialState_isNotEligible_untilMinActionsReached() {
        assertEquals(0, tracker.getActionCount())
        assertEquals(0, tracker.getDismissalCount())
        assertEquals(0L, tracker.getLastDismissalTimestampMs())
        assertFalse(tracker.hasRated())

        assertFalse(tracker.shouldShow(minActions = 2, snoozeDays = 3, maxDismissals = 3))

        assertEquals(1, tracker.incrementActionCount())
        assertFalse(tracker.shouldShow(minActions = 2, snoozeDays = 3, maxDismissals = 3))

        assertEquals(2, tracker.incrementActionCount())
        assertTrue(tracker.shouldShow(minActions = 2, snoozeDays = 3, maxDismissals = 3))
    }

    @Test
    fun incrementActionCount_supportsCustomStep_andIgnoresNonPositiveSteps() {
        assertEquals(0, tracker.incrementActionCount(0))
        assertEquals(0, tracker.incrementActionCount(-3))

        assertEquals(5, tracker.incrementActionCount(5))
        assertEquals(5, tracker.getActionCount())
        assertTrue(tracker.shouldShow(minActions = 5))
    }

    @Test
    fun incrementActionCount_clampsAtIntMaxValue() {
        store.putInt("srd_action_count", Int.MAX_VALUE - 2)
        val result = tracker.incrementActionCount(10)
        assertEquals(Int.MAX_VALUE, result)
    }

    @Test
    fun recordDismissal_snoozesForExactConfiguredDays() {
        tracker.incrementActionCount(2)
        assertTrue(tracker.shouldShow(minActions = 2, snoozeDays = 3, maxDismissals = 3))

        val dismissals = tracker.recordDismissal()
        assertEquals(1, dismissals)
        assertEquals(nowMs, tracker.getLastDismissalTimestampMs())
        assertFalse(tracker.shouldShow(minActions = 2, snoozeDays = 3, maxDismissals = 3))

        // 1 millisecond before snooze expires -> still blocked
        nowMs += (3L * SmartRateTracker.MILLIS_PER_DAY) - 1L
        assertFalse(tracker.shouldShow(minActions = 2, snoozeDays = 3, maxDismissals = 3))

        // Exact snooze expiration -> eligible again
        nowMs += 1L
        assertTrue(tracker.shouldShow(minActions = 2, snoozeDays = 3, maxDismissals = 3))
    }

    @Test
    fun recordDismissal_zeroSnoozeDays_allowsImmediateReshowUntilMaxDismissals() {
        tracker.incrementActionCount(2)

        tracker.recordDismissal()
        assertTrue(tracker.shouldShow(minActions = 2, snoozeDays = 0, maxDismissals = 3))

        tracker.recordDismissal()
        assertTrue(tracker.shouldShow(minActions = 2, snoozeDays = 0, maxDismissals = 3))

        tracker.recordDismissal()
        assertFalse(tracker.shouldShow(minActions = 2, snoozeDays = 0, maxDismissals = 3))
    }

    @Test
    fun maxDismissalsCap_permanentlySuppressesPrompt_evenAfterSnoozeExpires() {
        tracker.incrementActionCount(10)

        repeat(3) {
            assertTrue(tracker.shouldShow(minActions = 2, snoozeDays = 3, maxDismissals = 3))
            tracker.recordDismissal()
            nowMs += 3L * SmartRateTracker.MILLIS_PER_DAY
        }

        assertEquals(3, tracker.getDismissalCount())
        assertFalse(tracker.shouldShow(minActions = 2, snoozeDays = 3, maxDismissals = 3))

        // Even 365 days later, maxDismissals cap still blocks
        nowMs += 365L * SmartRateTracker.MILLIS_PER_DAY
        assertFalse(tracker.shouldShow(minActions = 2, snoozeDays = 3, maxDismissals = 3))
    }

    @Test
    fun markRated_blocksAllFuturePrompts() {
        tracker.incrementActionCount(5)
        assertTrue(tracker.shouldShow())

        tracker.markRated()
        assertTrue(tracker.hasRated())
        assertFalse(tracker.shouldShow(minActions = 0, snoozeDays = 0, maxDismissals = 10))
    }

    @Test
    fun reset_clearsAllState_andAllowsFreshCycle() {
        tracker.incrementActionCount(5)
        tracker.recordDismissal()
        tracker.markRated()
        assertFalse(tracker.shouldShow())

        tracker.reset()

        assertEquals(0, tracker.getActionCount())
        assertEquals(0, tracker.getDismissalCount())
        assertEquals(0L, tracker.getLastDismissalTimestampMs())
        assertFalse(tracker.hasRated())
        assertFalse(tracker.shouldShow(minActions = 2))

        tracker.incrementActionCount(2)
        assertTrue(tracker.shouldShow(minActions = 2))
    }

    @Test
    fun edgeCases_negativeParametersAndClockSkew() {
        // Negative parameters are coerced safely to 0
        assertFalse(tracker.shouldShow(minActions = -1, snoozeDays = -2, maxDismissals = 0))
        assertTrue(tracker.shouldShow(minActions = -1, snoozeDays = -2, maxDismissals = 1))

        // Clock moves backwards after a dismissal -> stays snoozed safely
        tracker.recordDismissal()
        nowMs -= 10_000L
        assertFalse(tracker.shouldShow(minActions = 0, snoozeDays = 3, maxDismissals = 3))
    }
}
