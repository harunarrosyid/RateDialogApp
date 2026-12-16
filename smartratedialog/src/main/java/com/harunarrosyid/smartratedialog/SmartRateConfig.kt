package com.harunarrosyid.smartratedialog

import androidx.annotation.DrawableRes

/**
 * Full configuration for displaying SmartRate dialogs.
 * All user-facing texts can be passed from the host app's localized `strings.xml`.
 */
data class SmartRateConfig(
    val appName: String,
    val supportEmail: String = "",
    val packageName: String,
    @param:DrawableRes @get:DrawableRes val appIconRes: Int? = null,
    val titleText: String = "Enjoying $appName?",
    val messageText: String = "If you enjoy using $appName, please take a moment to rate it or share your feedback with us.",
    val btnRateText: String = "Rate Now",
    val btnLaterText: String = "Later",
    val btnFeedbackText: String = "Send Feedback",
    val promoHeaderText: String = "Check out our other apps",
    val promoActionText: String = "Get",
    val feedbackSubject: String = "Feedback for $appName",
    val feedbackBodyPrefix: String = "Hello Support Team,\n\nI would like to share the following feedback:\n\n",
    val includeDeviceInfoInEmail: Boolean = true,
    val emailChooserTitle: String = "Send Email",
    val emailCopiedMessage: String? = null,
    val reviewMode: ReviewMode = ReviewMode.IN_APP_REVIEW_WITH_FALLBACK,
    val minActions: Int = SmartRateTracker.DEFAULT_MIN_ACTIONS,
    val snoozeDays: Int = SmartRateTracker.DEFAULT_SNOOZE_DAYS,
    val maxDismissals: Int = SmartRateTracker.DEFAULT_MAX_DISMISSALS,
    val prefsName: String = SmartRateTracker.DEFAULT_PREFS_NAME,
    val promoApps: List<PromoItem> = emptyList(),
    val promoImageLoader: PromoImageLoader? = null,
    val style: SmartRateStyle = SmartRateStyle(),
    val onRateClicked: (() -> Unit)? = null,
    val onFeedbackClicked: (() -> Unit)? = null,
    val onLaterClicked: (() -> Unit)? = null,
    val onPromoClicked: ((PromoItem) -> Unit)? = null,
    val onDismissed: (() -> Unit)? = null,
    val enableFeedbackForm: Boolean = true,
    val prioritizeGmail: Boolean = true,
    val feedbackCategories: List<FeedbackCategory> = FeedbackCategory.defaultCategories(),
    val feedbackFormTitle: String = "Send Feedback",
    val feedbackFormSubtitle: String = "Choose a topic, describe the details, and attach files if needed.",
    val feedbackCategoryLabel: String = "Category",
    val feedbackMessageLabel: String = "Your Message",
    val feedbackMessageHint: String = "Write your feedback here...",
    val feedbackMessageRequiredError: String = "Please enter your message before sending.",
    val feedbackAttachmentLabel: String = "Attachments (optional)",
    val feedbackAddAttachmentText: String = "Attach file",
    val feedbackMaxAttachments: Int = 5,
    val feedbackMaxAttachmentSizeBytes: Long = 20L * 1024L * 1024L,
    val feedbackMaxAttachmentsReachedMessage: String = "You can attach up to %d files.",
    val feedbackAttachmentTooLargeMessage: String = "Total attachment size exceeds the 20 MB limit.",
    val feedbackAttachmentReadErrorMessage: String = "Couldn't read the selected file.",
    val feedbackIncludeDeviceInfoLabel: String = "Include app & device info",
    val feedbackSendButtonText: String = "Send via Email",
    val feedbackAttachmentMimeTypes: List<String> = listOf("*/*"),
    val onFeedbackSubmitted: ((FeedbackSubmission) -> Unit)? = null
) {
    class Builder(
        private val appName: String,
        private val packageName: String
    ) {
        private var supportEmail: String = ""
        @DrawableRes private var appIconRes: Int? = null
        private var titleText: String = "Enjoying $appName?"
        private var messageText: String = "If you enjoy using $appName, please take a moment to rate it or share your feedback with us."
        private var btnRateText: String = "Rate Now"
        private var btnLaterText: String = "Later"
        private var btnFeedbackText: String = "Send Feedback"
        private var promoHeaderText: String = "Check out our other apps"
        private var promoActionText: String = "Get"
        private var feedbackSubject: String = "Feedback for $appName"
        private var feedbackBodyPrefix: String = "Hello Support Team,\n\nI would like to share the following feedback:\n\n"
        private var includeDeviceInfoInEmail: Boolean = true
        private var emailChooserTitle: String = "Send Email"
        private var emailCopiedMessage: String? = null
        private var reviewMode: ReviewMode = ReviewMode.IN_APP_REVIEW_WITH_FALLBACK
        private var minActions: Int = SmartRateTracker.DEFAULT_MIN_ACTIONS
        private var snoozeDays: Int = SmartRateTracker.DEFAULT_SNOOZE_DAYS
        private var maxDismissals: Int = SmartRateTracker.DEFAULT_MAX_DISMISSALS
        private var prefsName: String = SmartRateTracker.DEFAULT_PREFS_NAME
        private var promoApps: List<PromoItem> = emptyList()
        private var promoImageLoader: PromoImageLoader? = null
        private var style: SmartRateStyle = SmartRateStyle()
        private var onRateClicked: (() -> Unit)? = null
        private var onFeedbackClicked: (() -> Unit)? = null
        private var onLaterClicked: (() -> Unit)? = null
        private var onPromoClicked: ((PromoItem) -> Unit)? = null
        private var onDismissed: (() -> Unit)? = null
        private var enableFeedbackForm: Boolean = true
        private var prioritizeGmail: Boolean = true
        private var feedbackCategories: List<FeedbackCategory> = FeedbackCategory.defaultCategories()
        private var feedbackFormTitle: String = "Send Feedback"
        private var feedbackFormSubtitle: String = "Choose a topic, describe the details, and attach files if needed."
        private var feedbackCategoryLabel: String = "Category"
        private var feedbackMessageLabel: String = "Your Message"
        private var feedbackMessageHint: String = "Write your feedback here..."
        private var feedbackMessageRequiredError: String = "Please enter your message before sending."
        private var feedbackAttachmentLabel: String = "Attachments (optional)"
        private var feedbackAddAttachmentText: String = "Attach file"
        private var feedbackMaxAttachments: Int = 5
        private var feedbackMaxAttachmentSizeBytes: Long = 20L * 1024L * 1024L
        private var feedbackMaxAttachmentsReachedMessage: String = "You can attach up to %d files."
        private var feedbackAttachmentTooLargeMessage: String = "Total attachment size exceeds the 20 MB limit."
        private var feedbackAttachmentReadErrorMessage: String = "Couldn't read the selected file."
        private var feedbackIncludeDeviceInfoLabel: String = "Include app & device info"
        private var feedbackSendButtonText: String = "Send via Email"
        private var feedbackAttachmentMimeTypes: List<String> = listOf("*/*")
        private var onFeedbackSubmitted: ((FeedbackSubmission) -> Unit)? = null

        fun supportEmail(email: String) = apply { supportEmail = email }
        fun appIconRes(@DrawableRes iconRes: Int?) = apply { appIconRes = iconRes }
        fun titleText(text: String) = apply { titleText = text }
        fun messageText(text: String) = apply { messageText = text }
        fun btnRateText(text: String) = apply { btnRateText = text }
        fun btnLaterText(text: String) = apply { btnLaterText = text }
        fun btnFeedbackText(text: String) = apply { btnFeedbackText = text }
        fun promoHeaderText(text: String) = apply { promoHeaderText = text }
        fun promoActionText(text: String) = apply { promoActionText = text }
        fun feedbackSubject(subject: String) = apply { feedbackSubject = subject }
        fun feedbackBodyPrefix(prefix: String) = apply { feedbackBodyPrefix = prefix }
        fun includeDeviceInfoInEmail(include: Boolean) = apply { includeDeviceInfoInEmail = include }
        fun emailChooserTitle(title: String) = apply { emailChooserTitle = title }
        fun emailCopiedMessage(message: String?) = apply { emailCopiedMessage = message }
        fun reviewMode(mode: ReviewMode) = apply { reviewMode = mode }
        fun minActions(actions: Int) = apply { minActions = actions }
        fun snoozeDays(days: Int) = apply { snoozeDays = days }
        fun maxDismissals(max: Int) = apply { maxDismissals = max }
        fun prefsName(name: String) = apply { prefsName = name }
        fun promoApps(apps: List<PromoItem>) = apply { promoApps = apps }
        fun promoImageLoader(loader: PromoImageLoader?) = apply { promoImageLoader = loader }
        fun style(style: SmartRateStyle) = apply { this.style = style }
        fun onRateClicked(listener: (() -> Unit)?) = apply { onRateClicked = listener }
        fun onFeedbackClicked(listener: (() -> Unit)?) = apply { onFeedbackClicked = listener }
        fun onLaterClicked(listener: (() -> Unit)?) = apply { onLaterClicked = listener }
        fun onPromoClicked(listener: ((PromoItem) -> Unit)?) = apply { onPromoClicked = listener }
        fun onDismissed(listener: (() -> Unit)?) = apply { onDismissed = listener }
        fun enableFeedbackForm(enabled: Boolean) = apply { enableFeedbackForm = enabled }
        fun prioritizeGmail(prioritize: Boolean) = apply { prioritizeGmail = prioritize }
        fun feedbackCategories(categories: List<FeedbackCategory>) = apply { feedbackCategories = categories }
        fun feedbackFormTitle(title: String) = apply { feedbackFormTitle = title }
        fun feedbackFormSubtitle(subtitle: String) = apply { feedbackFormSubtitle = subtitle }
        fun feedbackCategoryLabel(label: String) = apply { feedbackCategoryLabel = label }
        fun feedbackMessageLabel(label: String) = apply { feedbackMessageLabel = label }
        fun feedbackMessageHint(hint: String) = apply { feedbackMessageHint = hint }
        fun feedbackMessageRequiredError(error: String) = apply { feedbackMessageRequiredError = error }
        fun feedbackAttachmentLabel(label: String) = apply { feedbackAttachmentLabel = label }
        fun feedbackAddAttachmentText(text: String) = apply { feedbackAddAttachmentText = text }
        fun feedbackMaxAttachments(max: Int) = apply { feedbackMaxAttachments = max }
        fun feedbackMaxAttachmentSizeBytes(bytes: Long) = apply { feedbackMaxAttachmentSizeBytes = bytes }
        fun feedbackMaxAttachmentsReachedMessage(message: String) = apply { feedbackMaxAttachmentsReachedMessage = message }
        fun feedbackAttachmentTooLargeMessage(message: String) = apply { feedbackAttachmentTooLargeMessage = message }
        fun feedbackAttachmentReadErrorMessage(message: String) = apply { feedbackAttachmentReadErrorMessage = message }
        fun feedbackIncludeDeviceInfoLabel(label: String) = apply { feedbackIncludeDeviceInfoLabel = label }
        fun feedbackSendButtonText(text: String) = apply { feedbackSendButtonText = text }
        fun feedbackAttachmentMimeTypes(mimeTypes: List<String>) = apply { feedbackAttachmentMimeTypes = mimeTypes }
        fun onFeedbackSubmitted(listener: ((FeedbackSubmission) -> Unit)?) = apply { onFeedbackSubmitted = listener }

        fun build(): SmartRateConfig = SmartRateConfig(
            appName = appName,
            supportEmail = supportEmail,
            packageName = packageName,
            appIconRes = appIconRes,
            titleText = titleText,
            messageText = messageText,
            btnRateText = btnRateText,
            btnLaterText = btnLaterText,
            btnFeedbackText = btnFeedbackText,
            promoHeaderText = promoHeaderText,
            promoActionText = promoActionText,
            feedbackSubject = feedbackSubject,
            feedbackBodyPrefix = feedbackBodyPrefix,
            includeDeviceInfoInEmail = includeDeviceInfoInEmail,
            emailChooserTitle = emailChooserTitle,
            emailCopiedMessage = emailCopiedMessage,
            reviewMode = reviewMode,
            minActions = minActions,
            snoozeDays = snoozeDays,
            maxDismissals = maxDismissals,
            prefsName = prefsName,
            promoApps = promoApps,
            promoImageLoader = promoImageLoader,
            style = style,
            onRateClicked = onRateClicked,
            onFeedbackClicked = onFeedbackClicked,
            onLaterClicked = onLaterClicked,
            onPromoClicked = onPromoClicked,
            onDismissed = onDismissed,
            enableFeedbackForm = enableFeedbackForm,
            prioritizeGmail = prioritizeGmail,
            feedbackCategories = feedbackCategories,
            feedbackFormTitle = feedbackFormTitle,
            feedbackFormSubtitle = feedbackFormSubtitle,
            feedbackCategoryLabel = feedbackCategoryLabel,
            feedbackMessageLabel = feedbackMessageLabel,
            feedbackMessageHint = feedbackMessageHint,
            feedbackMessageRequiredError = feedbackMessageRequiredError,
            feedbackAttachmentLabel = feedbackAttachmentLabel,
            feedbackAddAttachmentText = feedbackAddAttachmentText,
            feedbackMaxAttachments = feedbackMaxAttachments,
            feedbackMaxAttachmentSizeBytes = feedbackMaxAttachmentSizeBytes,
            feedbackMaxAttachmentsReachedMessage = feedbackMaxAttachmentsReachedMessage,
            feedbackAttachmentTooLargeMessage = feedbackAttachmentTooLargeMessage,
            feedbackAttachmentReadErrorMessage = feedbackAttachmentReadErrorMessage,
            feedbackIncludeDeviceInfoLabel = feedbackIncludeDeviceInfoLabel,
            feedbackSendButtonText = feedbackSendButtonText,
            feedbackAttachmentMimeTypes = feedbackAttachmentMimeTypes,
            onFeedbackSubmitted = onFeedbackSubmitted
        )
    }
}
