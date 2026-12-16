package com.harunarrosyid.smartratedialog

/**
 * Represents a selectable topic/category inside the SmartRate feedback form.
 */
data class FeedbackCategory(
    val id: String,
    val label: String,
    val subjectTag: String = label,
    val messageHint: String? = null
) {
    companion object {
        @JvmStatic
        fun defaultCategories(): List<FeedbackCategory> = listOf(
            FeedbackCategory(
                id = "criticism",
                label = "Criticism",
                subjectTag = "Criticism",
                messageHint = "Tell us what felt frustrating or didn't meet your expectations..."
            ),
            FeedbackCategory(
                id = "suggestion",
                label = "Suggestion",
                subjectTag = "Suggestion",
                messageHint = "Share your ideas or features you'd like to see improved..."
            ),
            FeedbackCategory(
                id = "review",
                label = "Review",
                subjectTag = "Review",
                messageHint = "Tell us about your overall experience using the app..."
            ),
            FeedbackCategory(
                id = "bug",
                label = "Bug",
                subjectTag = "Bug",
                messageHint = "Describe what happened and the steps to reproduce the issue..."
            )
        )
    }
}

/**
 * Payload emitted to [SmartRateConfig.onFeedbackSubmitted] when the user submits the feedback form.
 */
data class FeedbackSubmission(
    val category: FeedbackCategory?,
    val message: String,
    val attachmentCount: Int,
    val includeDeviceInfo: Boolean
)
