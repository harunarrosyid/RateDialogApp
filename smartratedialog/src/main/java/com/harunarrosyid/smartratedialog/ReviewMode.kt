package com.harunarrosyid.smartratedialog

/**
 * Controls how the primary "Rate" button behaves when tapped.
 */
enum class ReviewMode {
    /**
     * Attempts Google Play In-App Review via ReviewManagerFactory first and
     * automatically falls back to opening the Google Play Store listing if the
     * In-App Review flow cannot be started or fails.
     */
    IN_APP_REVIEW_WITH_FALLBACK,

    /**
     * Always opens the app's Google Play Store listing directly.
     * Guarantees an immediate visible response even if Play Core In-App Review quota is exhausted.
     */
    DIRECT_PLAY_STORE
}
