package com.harunarrosyid.smartratedialog

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.view.LayoutInflater
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import androidx.annotation.DrawableRes
import androidx.core.net.toUri
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.fragment.app.FragmentActivity
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.play.core.review.ReviewManagerFactory
import com.harunarrosyid.smartratedialog.SmartRateEmailHelper.findActivity
import kotlin.math.roundToInt

object SmartRate {

    @JvmStatic
    @JvmOverloads
    fun incrementActionCount(
        context: Context,
        step: Int = 1,
        prefsName: String = SmartRateTracker.DEFAULT_PREFS_NAME
    ): Int = SmartRateTracker(context, prefsName).incrementActionCount(step)

    @JvmStatic
    @JvmOverloads
    fun shouldShow(
        context: Context,
        minActions: Int = SmartRateTracker.DEFAULT_MIN_ACTIONS,
        snoozeDays: Int = SmartRateTracker.DEFAULT_SNOOZE_DAYS,
        maxDismissals: Int = SmartRateTracker.DEFAULT_MAX_DISMISSALS,
        prefsName: String = SmartRateTracker.DEFAULT_PREFS_NAME
    ): Boolean = SmartRateTracker(context, prefsName).shouldShow(minActions, snoozeDays, maxDismissals)

    @JvmStatic
    @JvmOverloads
    fun recordDismissal(
        context: Context,
        prefsName: String = SmartRateTracker.DEFAULT_PREFS_NAME
    ): Int = SmartRateTracker(context, prefsName).recordDismissal()

    @JvmStatic
    @JvmOverloads
    fun markRated(
        context: Context,
        prefsName: String = SmartRateTracker.DEFAULT_PREFS_NAME
    ) {
        SmartRateTracker(context, prefsName).markRated()
    }

    @JvmStatic
    @JvmOverloads
    fun reset(
        context: Context,
        prefsName: String = SmartRateTracker.DEFAULT_PREFS_NAME
    ) {
        SmartRateTracker(context, prefsName).reset()
    }

    /**
     * Checks [SmartRateTracker.shouldShow] using [config]'s thresholds and shows the dialog
     * only if eligible. Automatically marks rated on Rate tap and records dismissal on
     * Later, Feedback submission, or outside cancel.
     *
     * @return `true` if the dialog was shown, `false` otherwise.
     */
    @JvmStatic
    fun showIfEligible(
        context: Context,
        config: SmartRateConfig
    ): Boolean {
        val tracker = SmartRateTracker(context, config.prefsName)
        if (!tracker.shouldShow(config.minActions, config.snoozeDays, config.maxDismissals)) {
            return false
        }
        return showInternal(
            context = context,
            config = config,
            tracker = tracker,
            recordDismissals = true,
            startOnFeedbackStep = false
        ).shown
    }

    @JvmStatic
    @JvmOverloads
    fun showIfEligible(
        context: Context,
        appName: String,
        supportEmail: String = "",
        packageName: String = context.packageName,
        titleText: String = "Enjoying $appName?",
        messageText: String = "If you enjoy using $appName, please take a moment to rate it or share your feedback with us.",
        btnRateText: String = "Rate Now",
        btnLaterText: String = "Later",
        btnFeedbackText: String = "Send Feedback",
        promoHeaderText: String = "Check out our other apps",
        promoActionText: String = "Get",
        promoApps: List<PromoItem> = emptyList(),
        reviewMode: ReviewMode = ReviewMode.IN_APP_REVIEW_WITH_FALLBACK,
        minActions: Int = SmartRateTracker.DEFAULT_MIN_ACTIONS,
        snoozeDays: Int = SmartRateTracker.DEFAULT_SNOOZE_DAYS,
        maxDismissals: Int = SmartRateTracker.DEFAULT_MAX_DISMISSALS,
        style: SmartRateStyle = SmartRateStyle(),
        promoImageLoader: PromoImageLoader = DefaultPromoImageLoader,
        includeDeviceInfoInEmail: Boolean = true,
        feedbackSubject: String = "Feedback for $appName",
        feedbackBodyPrefix: String = "Hello Support Team,\n\nI would like to share the following feedback:\n\n",
        emailChooserTitle: String = "Send Email",
        emailCopiedMessage: String? = null,
        prefsName: String = SmartRateTracker.DEFAULT_PREFS_NAME,
        @DrawableRes appIconRes: Int? = null
    ): Boolean {
        val config = SmartRateConfig(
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
            style = style
        )
        return showIfEligible(context, config)
    }

    /**
     * Immediately displays the SmartRate bottom sheet using [config].
     * Uses [SmartRateBottomSheetDialogFragment] when [context] wraps a [FragmentActivity],
     * enabling the structured feedback form and attachment picker.
     */
    @JvmStatic
    fun show(
        context: Context,
        config: SmartRateConfig
    ): SmartRateBottomSheetDialogFragment? = showInternal(
        context = context,
        config = config,
        tracker = SmartRateTracker(context, config.prefsName),
        recordDismissals = false,
        startOnFeedbackStep = false
    ).fragment

    @JvmStatic
    @JvmOverloads
    fun show(
        context: Context,
        appName: String,
        supportEmail: String = "",
        packageName: String = context.packageName,
        titleText: String = "Enjoying $appName?",
        messageText: String = "If you enjoy using $appName, please take a moment to rate it or share your feedback with us.",
        btnRateText: String = "Rate Now",
        btnLaterText: String = "Later",
        btnFeedbackText: String = "Send Feedback",
        promoApps: List<PromoItem> = emptyList(),
        promoHeaderText: String = "Check out our other apps",
        promoActionText: String = "Get",
        reviewMode: ReviewMode = ReviewMode.IN_APP_REVIEW_WITH_FALLBACK,
        style: SmartRateStyle = SmartRateStyle(),
        promoImageLoader: PromoImageLoader = DefaultPromoImageLoader,
        includeDeviceInfoInEmail: Boolean = true,
        feedbackSubject: String = "Feedback for $appName",
        feedbackBodyPrefix: String = "Hello Support Team,\n\nI would like to share the following feedback:\n\n",
        emailChooserTitle: String = "Send Email",
        emailCopiedMessage: String? = null,
        prefsName: String = SmartRateTracker.DEFAULT_PREFS_NAME,
        @DrawableRes appIconRes: Int? = null
    ): SmartRateBottomSheetDialogFragment? {
        val config = SmartRateConfig(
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
            prefsName = prefsName,
            promoApps = promoApps,
            promoImageLoader = promoImageLoader,
            style = style
        )
        return show(context, config)
    }

    /**
     * Opens the structured feedback form directly (useful from a Settings or Help screen).
     * Falls back to launching the email client directly if [context] is not a [FragmentActivity]
     * or [SmartRateConfig.enableFeedbackForm] is `false`.
     */
    @JvmStatic
    fun showFeedback(
        context: Context,
        config: SmartRateConfig
    ): SmartRateBottomSheetDialogFragment? {
        if (config.supportEmail.isBlank()) return null
        if (!config.enableFeedbackForm) {
            sendFeedbackEmail(
                context = context,
                email = config.supportEmail,
                appName = config.appName,
                subject = config.feedbackSubject,
                bodyPrefix = config.feedbackBodyPrefix,
                includeDeviceInfo = config.includeDeviceInfoInEmail,
                chooserTitle = config.emailChooserTitle,
                emailCopiedMessage = config.emailCopiedMessage,
                prioritizeGmail = config.prioritizeGmail
            )
            return null
        }

        val result = showInternal(
            context = context,
            config = config,
            tracker = SmartRateTracker(context, config.prefsName),
            recordDismissals = false,
            startOnFeedbackStep = true
        )
        if (!result.shown) {
            sendFeedbackEmail(
                context = context,
                email = config.supportEmail,
                appName = config.appName,
                subject = config.feedbackSubject,
                bodyPrefix = config.feedbackBodyPrefix,
                includeDeviceInfo = config.includeDeviceInfoInEmail,
                chooserTitle = config.emailChooserTitle,
                emailCopiedMessage = config.emailCopiedMessage,
                prioritizeGmail = config.prioritizeGmail
            )
        }
        return result.fragment
    }

    private data class ShowResult(
        val shown: Boolean,
        val fragment: SmartRateBottomSheetDialogFragment?
    )

    private fun showInternal(
        context: Context,
        config: SmartRateConfig,
        tracker: SmartRateTracker,
        recordDismissals: Boolean,
        startOnFeedbackStep: Boolean
    ): ShowResult {
        val hostActivity = context.findActivity()
        if (hostActivity != null && (hostActivity.isFinishing || hostActivity.isDestroyed)) {
            return ShowResult(shown = false, fragment = null)
        }

        if (hostActivity is FragmentActivity) {
            val fm = hostActivity.supportFragmentManager
            val existing = fm.findFragmentByTag(SmartRateBottomSheetDialogFragment.TAG)
            if (existing != null && existing.isAdded) {
                return ShowResult(
                    shown = true,
                    fragment = existing as? SmartRateBottomSheetDialogFragment
                )
            }

            val sessionId = SmartRateSessionStore.put(
                SmartRateSheetSession(
                    config = config,
                    recordDismissals = recordDismissals,
                    startOnFeedbackStep = startOnFeedbackStep
                )
            )
            val fragment = SmartRateBottomSheetDialogFragment.newInstance(sessionId)
            try {
                if (!fm.isStateSaved) {
                    fragment.show(fm, SmartRateBottomSheetDialogFragment.TAG)
                } else {
                    fm.beginTransaction()
                        .add(fragment, SmartRateBottomSheetDialogFragment.TAG)
                        .commitAllowingStateLoss()
                }
                return ShowResult(shown = true, fragment = fragment)
            } catch (_: Exception) {
                SmartRateSessionStore.remove(sessionId)
                return ShowResult(shown = false, fragment = null)
            }
        }

        if (startOnFeedbackStep) {
            return ShowResult(shown = false, fragment = null)
        }

        val fallbackShown = showFallbackDialog(context, config, tracker, recordDismissals)
        return ShowResult(shown = fallbackShown, fragment = null)
    }

    private fun showFallbackDialog(
        context: Context,
        config: SmartRateConfig,
        tracker: SmartRateTracker,
        recordDismissals: Boolean
    ): Boolean {
        val bottomSheet = BottomSheetDialog(context)
        val view = LayoutInflater.from(context)
            .inflate(R.layout.dialog_bottom_smart_rate, FrameLayout(context), false)
        bottomSheet.setContentView(view)

        val rootLayout = view.findViewById<LinearLayout>(R.id.srdRoot)
        val dragHandle = view.findViewById<View>(R.id.vDragHandle)

        val colors = SmartRateUiUtils.resolveColors(context, config.style)
        val sheetRadiusPx = SmartRateUiUtils.dpToPx(context, config.style.sheetCornerRadiusDp)

        rootLayout.background = SmartRateUiUtils.createTopRoundedSurfaceDrawable(
            surfaceColor = colors.surfaceColor,
            topCornerRadiusPx = sheetRadiusPx
        )
        dragHandle.visibility = if (config.style.showDragHandle) View.VISIBLE else View.GONE
        dragHandle.background = SmartRateUiUtils.createRoundedRectDrawable(
            fillColor = colors.dragHandleColor,
            cornerRadiusPx = SmartRateUiUtils.dpToPx(context, 2f)
        )

        val baseBottomPadding = rootLayout.paddingBottom
        ViewCompat.setOnApplyWindowInsetsListener(rootLayout) { v, insets ->
            val navInsets = insets.getInsets(
                WindowInsetsCompat.Type.navigationBars() or WindowInsetsCompat.Type.displayCutout()
            )
            v.setPaddingRelative(
                v.paddingStart,
                v.paddingTop,
                v.paddingEnd,
                baseBottomPadding + navInsets.bottom
            )
            insets
        }

        bottomSheet.setOnShowListener { dialogInterface ->
            val sheetDialog = dialogInterface as? BottomSheetDialog ?: return@setOnShowListener
            val bottomSheetFrame = sheetDialog.findViewById<FrameLayout>(
                com.google.android.material.R.id.design_bottom_sheet
            ) ?: return@setOnShowListener
            bottomSheetFrame.setBackgroundColor(Color.TRANSPARENT)
            BottomSheetBehavior.from(bottomSheetFrame).apply {
                state = BottomSheetBehavior.STATE_EXPANDED
                skipCollapsed = true
                maxWidth = SmartRateUiUtils.dpToPx(context, 520f).roundToInt()
            }
        }

        var actionHandled = false

        SmartRateViewBinder.bindRateStep(
            view = view,
            context = context,
            config = config,
            colors = colors,
            onRateTap = {
                actionHandled = true
                tracker.markRated()
                config.onRateClicked?.invoke()
                bottomSheet.dismiss()
                launchReview(context, config.packageName, config.reviewMode)
            },
            onFeedbackTap = {
                actionHandled = true
                if (recordDismissals) {
                    tracker.recordDismissal()
                }
                config.onFeedbackClicked?.invoke()
                bottomSheet.dismiss()
                sendFeedbackEmail(
                    context = context,
                    email = config.supportEmail,
                    appName = config.appName,
                    subject = config.feedbackSubject,
                    bodyPrefix = config.feedbackBodyPrefix,
                    includeDeviceInfo = config.includeDeviceInfoInEmail,
                    chooserTitle = config.emailChooserTitle,
                    emailCopiedMessage = config.emailCopiedMessage,
                    prioritizeGmail = config.prioritizeGmail
                )
            },
            onLaterTap = {
                actionHandled = true
                if (recordDismissals) {
                    tracker.recordDismissal()
                }
                config.onLaterClicked?.invoke()
                bottomSheet.dismiss()
            }
        )

        bottomSheet.setOnCancelListener {
            if (!actionHandled && recordDismissals) {
                tracker.recordDismissal()
            }
        }

        bottomSheet.setOnDismissListener {
            config.onDismissed?.invoke()
        }

        bottomSheet.show()
        return true
    }

    internal fun launchReview(
        context: Context,
        packageName: String,
        reviewMode: ReviewMode
    ) {
        if (reviewMode == ReviewMode.DIRECT_PLAY_STORE) {
            openPlayStore(context, packageName)
            return
        }

        val activity = context.findActivity()
        if (activity == null || activity.isFinishing || activity.isDestroyed) {
            openPlayStore(context, packageName)
            return
        }

        val appContext = activity.applicationContext
        try {
            val reviewManager = ReviewManagerFactory.create(activity)
            val request = reviewManager.requestReviewFlow()
            request.addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    val reviewInfo = task.result
                    if (!activity.isFinishing && !activity.isDestroyed) {
                        val flow = reviewManager.launchReviewFlow(activity, reviewInfo)
                        flow.addOnFailureListener {
                            openPlayStore(appContext, packageName)
                        }
                    }
                } else {
                    openPlayStore(appContext, packageName)
                }
            }
        } catch (_: Exception) {
            openPlayStore(appContext, packageName)
        }
    }

    @JvmStatic
    fun openPlayStore(context: Context, packageName: String) {
        val marketIntent = Intent(
            Intent.ACTION_VIEW,
            "market://details?id=$packageName".toUri()
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(marketIntent)
        } catch (_: ActivityNotFoundException) {
            val webIntent = Intent(
                Intent.ACTION_VIEW,
                "https://play.google.com/store/apps/details?id=$packageName".toUri()
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                context.startActivity(webIntent)
            } catch (_: Exception) {
                // No browser or Play Store installed on device.
            }
        }
    }

    @JvmStatic
    @JvmOverloads
    fun sendFeedbackEmail(
        context: Context,
        email: String,
        appName: String,
        subject: String = "Feedback for $appName",
        bodyPrefix: String = "Hello Support Team,\n\nI would like to share the following feedback:\n\n",
        includeDeviceInfo: Boolean = true,
        chooserTitle: String = "Send Email",
        emailCopiedMessage: String? = null,
        attachmentUris: List<Uri> = emptyList(),
        prioritizeGmail: Boolean = true
    ) {
        val body = SmartRateEmailHelper.buildLegacyFeedbackBody(
            context = context,
            appName = appName,
            bodyPrefix = bodyPrefix,
            includeDeviceInfo = includeDeviceInfo
        )
        SmartRateEmailHelper.sendEmail(
            context = context,
            email = email,
            appName = appName,
            subject = subject,
            body = body,
            chooserTitle = chooserTitle,
            emailCopiedMessage = emailCopiedMessage,
            attachmentUris = attachmentUris,
            prioritizeGmail = prioritizeGmail
        )
    }
}
