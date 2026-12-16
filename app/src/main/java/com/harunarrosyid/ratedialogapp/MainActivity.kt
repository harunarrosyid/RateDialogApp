package com.harunarrosyid.ratedialogapp

import android.graphics.Color
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.harunarrosyid.smartratedialog.FeedbackCategory
import com.harunarrosyid.smartratedialog.PromoItem
import com.harunarrosyid.smartratedialog.ReviewMode
import com.harunarrosyid.smartratedialog.SmartRate
import com.harunarrosyid.smartratedialog.SmartRateConfig
import com.harunarrosyid.smartratedialog.SmartRateStyle
import com.harunarrosyid.smartratedialog.SmartRateTracker

class MainActivity : AppCompatActivity() {

    private lateinit var tvTrackerStatus: TextView
    private lateinit var tracker: SmartRateTracker

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        tracker = SmartRateTracker(this)
        tvTrackerStatus = findViewById(R.id.tvTrackerStatus)

        findViewById<Button>(R.id.btnThemeLight).setOnClickListener {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
        }

        findViewById<Button>(R.id.btnThemeDark).setOnClickListener {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
        }

        findViewById<Button>(R.id.btnShowAdaptive).setOnClickListener {
            SmartRate.show(this, buildBaseConfig(ReviewMode.IN_APP_REVIEW_WITH_FALLBACK))
        }

        findViewById<Button>(R.id.btnShowGoldTheme).setOnClickListener {
            val goldStyle = SmartRateStyle(
                accentColor = Color.parseColor("#FFB300"),
                sheetCornerRadiusDp = 28f,
                buttonCornerRadiusDp = 14f,
                promoButtonCornerRadiusDp = 18f
            )
            SmartRate.show(
                context = this,
                config = buildBaseConfig(ReviewMode.DIRECT_PLAY_STORE).copy(
                    appIconRes = R.mipmap.ic_launcher_round,
                    style = goldStyle,
                    promoApps = samplePromoApps()
                )
            )
        }

        findViewById<Button>(R.id.btnShowFeedbackDirect).setOnClickListener {
            SmartRate.showFeedback(
                context = this,
                config = buildIndonesianFeedbackConfig()
            )
        }

        findViewById<Button>(R.id.btnIncrementAction).setOnClickListener {
            SmartRate.incrementActionCount(this)
            refreshStatus()
        }

        findViewById<Button>(R.id.btnShowIfEligible).setOnClickListener {
            val shown = SmartRate.showIfEligible(
                context = this,
                config = buildBaseConfig(ReviewMode.IN_APP_REVIEW_WITH_FALLBACK).copy(
                    promoApps = samplePromoApps(),
                    onDismissed = { refreshStatus() }
                )
            )
            if (!shown) {
                Toast.makeText(
                    this,
                    "Not eligible yet (actions=${tracker.getActionCount()}, dismissals=${tracker.getDismissalCount()}, rated=${tracker.hasRated()})",
                    Toast.LENGTH_SHORT
                ).show()
            }
            refreshStatus()
        }

        findViewById<Button>(R.id.btnResetTracker).setOnClickListener {
            SmartRate.reset(this)
            refreshStatus()
        }

        refreshStatus()
    }

    private fun buildBaseConfig(reviewMode: ReviewMode): SmartRateConfig {
        val appName = getString(R.string.app_name)
        val supportEmail = "support@harunarrosyid.com"
        return SmartRateConfig(
            appName = appName,
            supportEmail = supportEmail,
            packageName = packageName,
            titleText = getString(R.string.rate_title, appName),
            messageText = getString(R.string.rate_message, appName),
            btnRateText = getString(R.string.rate_now),
            btnLaterText = getString(R.string.rate_later),
            btnFeedbackText = getString(R.string.rate_feedback),
            promoHeaderText = getString(R.string.rate_promo_header),
            promoActionText = getString(R.string.rate_promo_get),
            feedbackSubject = getString(R.string.rate_email_subject, appName),
            emailCopiedMessage = getString(R.string.rate_email_copied, supportEmail),
            reviewMode = reviewMode,
            onDismissed = { refreshStatus() }
        )
    }

    private fun buildIndonesianFeedbackConfig(): SmartRateConfig {
        return buildBaseConfig(ReviewMode.IN_APP_REVIEW_WITH_FALLBACK).copy(
            feedbackFormTitle = getString(R.string.feedback_form_title),
            feedbackFormSubtitle = getString(R.string.feedback_form_subtitle),
            feedbackCategoryLabel = getString(R.string.feedback_category_label),
            feedbackMessageLabel = getString(R.string.feedback_message_label),
            feedbackMessageHint = getString(R.string.feedback_message_hint),
            feedbackMessageRequiredError = getString(R.string.feedback_message_required),
            feedbackAttachmentLabel = getString(R.string.feedback_attachment_label),
            feedbackAddAttachmentText = getString(R.string.feedback_add_attachment),
            feedbackIncludeDeviceInfoLabel = getString(R.string.feedback_include_device_info),
            feedbackSendButtonText = getString(R.string.feedback_send_button),
            feedbackCategories = listOf(
                FeedbackCategory(
                    id = "kritik",
                    label = getString(R.string.feedback_cat_criticism),
                    subjectTag = "Kritik",
                    messageHint = "Ceritakan hal yang kurang nyaman atau perlu diperbaiki..."
                ),
                FeedbackCategory(
                    id = "saran",
                    label = getString(R.string.feedback_cat_suggestion),
                    subjectTag = "Saran",
                    messageHint = "Tulis ide fitur atau peningkatan yang kamu harapkan..."
                ),
                FeedbackCategory(
                    id = "ulasan",
                    label = getString(R.string.feedback_cat_review),
                    subjectTag = "Ulasan",
                    messageHint = "Bagikan pengalamanmu menggunakan aplikasi ini..."
                ),
                FeedbackCategory(
                    id = "bug",
                    label = getString(R.string.feedback_cat_bug),
                    subjectTag = "Bug",
                    messageHint = "Jelaskan bug yang terjadi beserta langkah-langkahnya..."
                )
            ),
            onFeedbackSubmitted = { submission ->
                Toast.makeText(
                    this,
                    "Membuka email (${submission.category?.label ?: "-"}, ${submission.attachmentCount} lampiran)",
                    Toast.LENGTH_SHORT
                ).show()
            }
        )
    }

    private fun samplePromoApps(): List<PromoItem> = listOf(
        PromoItem(
            title = "iNotes",
            description = "Clean offline notes & checklists with gold theme",
            iconRes = R.mipmap.ic_launcher_round,
            actionUrl = "https://play.google.com/store/apps/details?id=com.harunarrosyid.inotes",
            actionText = getString(R.string.rate_promo_get)
        ),
        PromoItem(
            title = "ScanBox",
            description = "Fast document scanner & PDF tools",
            iconRes = R.mipmap.ic_launcher,
            actionUrl = "https://play.google.com/store/apps/details?id=com.harunarrosyid.scanbox"
        )
    )

    private fun refreshStatus() {
        val eligible = SmartRate.shouldShow(this)
        tvTrackerStatus.text = buildString {
            append("Actions: ").append(tracker.getActionCount())
            append(" | Dismissals: ").append(tracker.getDismissalCount())
            append(" | Rated: ").append(tracker.hasRated())
            append(" | Eligible: ").append(eligible)
        }
    }
}
