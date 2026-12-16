package com.harunarrosyid.smartratedialog

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SmartRateConfigTest {

    @Test
    fun promoItem_supportsUrlOnly_resOnly_andCustomActionText() {
        val legacyStyle = PromoItem(
            title = "ILoveIMG",
            description = "Compress and resize photos",
            iconUrl = "https://example.com/icon.png",
            actionUrl = "https://play.google.com/store/apps/details?id=com.example.iloveimg"
        )
        assertEquals("ILoveIMG", legacyStyle.title)
        assertNull(legacyStyle.iconRes)
        assertNull(legacyStyle.actionText)

        val localIconItem = PromoItem(
            title = "iNotes",
            description = "Fast offline notes",
            actionUrl = "https://play.google.com/store/apps/details?id=com.example.inotes",
            iconRes = 12345,
            actionText = "Install"
        )
        assertNull(localIconItem.iconUrl)
        assertEquals(12345, localIconItem.iconRes)
        assertEquals("Install", localIconItem.actionText)
    }

    @Test
    fun styleBuilder_appliesOverridesAndDefaults() {
        val defaultStyle = SmartRateStyle()
        assertEquals(28f, defaultStyle.sheetCornerRadiusDp, 0.01f)
        assertEquals(14f, defaultStyle.buttonCornerRadiusDp, 0.01f)
        assertEquals(18f, defaultStyle.promoButtonCornerRadiusDp, 0.01f)
        assertTrue(defaultStyle.showDragHandle)
        assertTrue(defaultStyle.showHeaderIcon)
        assertTrue(defaultStyle.centerHeader)
        assertTrue(defaultStyle.outlinedFeedbackButton)
        assertNull(defaultStyle.accentColor)

        val custom = SmartRateStyle.Builder()
            .accentColor(0xFFFFB300.toInt())
            .surfaceColor(0xFF121212.toInt())
            .sheetCornerRadiusDp(24f)
            .buttonCornerRadiusDp(12f)
            .promoButtonCornerRadiusDp(16f)
            .showDragHandle(false)
            .showHeaderIcon(false)
            .centerHeader(false)
            .outlinedFeedbackButton(false)
            .build()

        assertEquals(0xFFFFB300.toInt(), custom.accentColor)
        assertEquals(0xFF121212.toInt(), custom.surfaceColor)
        assertEquals(24f, custom.sheetCornerRadiusDp, 0.01f)
        assertEquals(12f, custom.buttonCornerRadiusDp, 0.01f)
        assertEquals(16f, custom.promoButtonCornerRadiusDp, 0.01f)
        assertFalse(custom.showDragHandle)
        assertFalse(custom.showHeaderIcon)
        assertFalse(custom.centerHeader)
        assertFalse(custom.outlinedFeedbackButton)
    }

    @Test
    fun configBuilder_preservesLocalizedStringsAndThresholds() {
        val config = SmartRateConfig.Builder("iNotes", "com.harunarrosyid.inotes")
            .supportEmail("support@inotes.app")
            .titleText("Gefällt Ihnen iNotes?")
            .messageText("Bitte bewerten Sie unsere App im Play Store.")
            .btnRateText("Jetzt bewerten")
            .btnLaterText("Später erinnern")
            .btnFeedbackText("Feedback per E-Mail senden")
            .promoHeaderText("Weitere Apps entdecken")
            .promoActionText("Öffnen")
            .reviewMode(ReviewMode.DIRECT_PLAY_STORE)
            .minActions(4)
            .snoozeDays(7)
            .maxDismissals(2)
            .includeDeviceInfoInEmail(false)
            .build()

        assertEquals("iNotes", config.appName)
        assertEquals("com.harunarrosyid.inotes", config.packageName)
        assertEquals("support@inotes.app", config.supportEmail)
        assertEquals("Gefällt Ihnen iNotes?", config.titleText)
        assertEquals("Später erinnern", config.btnLaterText)
        assertEquals("Öffnen", config.promoActionText)
        assertEquals(ReviewMode.DIRECT_PLAY_STORE, config.reviewMode)
        assertEquals(4, config.minActions)
        assertEquals(7, config.snoozeDays)
        assertEquals(2, config.maxDismissals)
        assertFalse(config.includeDeviceInfoInEmail)
    }

    @Test
    fun configBuilder_preservesFeedbackFormAndGmailOptions() {
        val defaultConfig = SmartRateConfig(
            appName = "iNotes",
            packageName = "com.harunarrosyid.inotes"
        )
        assertTrue(defaultConfig.enableFeedbackForm)
        assertTrue(defaultConfig.prioritizeGmail)
        assertEquals(4, defaultConfig.feedbackCategories.size)
        assertEquals(
            listOf("criticism", "suggestion", "review", "bug"),
            defaultConfig.feedbackCategories.map { it.id }
        )

        val customCategories = listOf(
            FeedbackCategory(id = "kritik", label = "Kritik", subjectTag = "Kritik"),
            FeedbackCategory(id = "bug", label = "Bug", subjectTag = "Bug")
        )
        val customConfig = SmartRateConfig.Builder("iNotes", "com.harunarrosyid.inotes")
            .enableFeedbackForm(false)
            .prioritizeGmail(false)
            .feedbackCategories(customCategories)
            .feedbackFormTitle("Kirim Masukan")
            .feedbackMaxAttachments(3)
            .feedbackAttachmentMimeTypes(listOf("image/*", "application/pdf"))
            .build()

        assertFalse(customConfig.enableFeedbackForm)
        assertFalse(customConfig.prioritizeGmail)
        assertEquals(customCategories, customConfig.feedbackCategories)
        assertEquals("Kirim Masukan", customConfig.feedbackFormTitle)
        assertEquals(3, customConfig.feedbackMaxAttachments)
        assertEquals(listOf("image/*", "application/pdf"), customConfig.feedbackAttachmentMimeTypes)
    }
}
