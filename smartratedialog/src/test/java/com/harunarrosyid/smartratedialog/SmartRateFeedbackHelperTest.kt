package com.harunarrosyid.smartratedialog

import org.junit.Assert.assertEquals
import org.junit.Test

class SmartRateFeedbackHelperTest {

    @Test
    fun formatStructuredSubject_prependsCategoryTagWhenPresent() {
        val category = FeedbackCategory(id = "bug", label = "Bug", subjectTag = "Bug")
        assertEquals(
            "[Bug] Feedback for RateDialogApp",
            SmartRateEmailHelper.formatStructuredSubject("Feedback for RateDialogApp", category)
        )
    }

    @Test
    fun formatStructuredSubject_returnsBaseSubjectWhenCategoryMissingOrBlank() {
        assertEquals(
            "Feedback for RateDialogApp",
            SmartRateEmailHelper.formatStructuredSubject("Feedback for RateDialogApp", null)
        )
        val blankTagCategory = FeedbackCategory(id = "other", label = "Other", subjectTag = "   ")
        assertEquals(
            "Feedback for RateDialogApp",
            SmartRateEmailHelper.formatStructuredSubject("Feedback for RateDialogApp", blankTagCategory)
        )
    }

    @Test
    fun sanitizeFileName_stripsDirectoriesAndUnsafeCharacters() {
        assertEquals(
            "screenshot_01.png",
            FeedbackAttachmentHelper.sanitizeFileName("../sdcard/Pictures/screenshot 01.png", "image/png")
        )
        assertEquals(
            "attachment_1",
            FeedbackAttachmentHelper.sanitizeFileName("///", "application/octet-stream", fallbackIndex = 0)
        )
        assertEquals(
            "bug_log.txt",
            FeedbackAttachmentHelper.sanitizeFileName(
                rawName = "bug log",
                mimeType = "text/plain",
                extensionResolver = { if (it == "text/plain") "txt" else null }
            )
        )
    }
}
