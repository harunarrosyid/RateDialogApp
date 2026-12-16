package com.harunarrosyid.smartratedialog

import android.content.Context
import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import kotlin.math.roundToInt

internal object SmartRateViewBinder {

    fun bindRateStep(
        view: View,
        context: Context,
        config: SmartRateConfig,
        colors: ResolvedSmartRateColors,
        onRateTap: () -> Unit,
        onFeedbackTap: () -> Unit,
        onLaterTap: () -> Unit
    ) {
        val flHeaderIcon = view.findViewById<FrameLayout>(R.id.flHeaderIcon)
        val ivHeaderIcon = view.findViewById<ImageView>(R.id.ivHeaderIcon)
        val tvTitle = view.findViewById<TextView>(R.id.tvTitle)
        val tvMessage = view.findViewById<TextView>(R.id.tvMessage)
        val btnRate = view.findViewById<Button>(R.id.btnRate)
        val btnLater = view.findViewById<Button>(R.id.btnLater)
        val btnFeedback = view.findViewById<Button>(R.id.btnFeedback)
        val layoutPromo = view.findViewById<LinearLayout>(R.id.layoutPromo)
        val vPromoDivider = view.findViewById<View>(R.id.vPromoDivider)
        val tvPromoHeader = view.findViewById<TextView>(R.id.tvPromoHeader)
        val rvPromo = view.findViewById<RecyclerView>(R.id.rvPromo)

        val buttonRadiusPx = SmartRateUiUtils.dpToPx(context, config.style.buttonCornerRadiusDp)
        val promoButtonRadiusPx = SmartRateUiUtils.dpToPx(context, config.style.promoButtonCornerRadiusDp)
        val strokeWidthPx = SmartRateUiUtils.dpToPx(context, 1f).roundToInt().coerceAtLeast(1)

        if (config.style.showHeaderIcon) {
            flHeaderIcon.visibility = View.VISIBLE
            (flHeaderIcon.layoutParams as? LinearLayout.LayoutParams)?.let { params ->
                params.gravity = if (config.style.centerHeader) Gravity.CENTER_HORIZONTAL else Gravity.START
                flHeaderIcon.layoutParams = params
            }
            val customIconRes = config.appIconRes
            if (customIconRes != null) {
                flHeaderIcon.background = null
                ivHeaderIcon.clearColorFilter()
                ivHeaderIcon.setPadding(0, 0, 0, 0)
                ivHeaderIcon.scaleType = ImageView.ScaleType.CENTER_CROP
                ivHeaderIcon.clipToOutline = true
                ivHeaderIcon.background = SmartRateUiUtils.createRoundedRectDrawable(
                    fillColor = colors.surfaceColor,
                    cornerRadiusPx = SmartRateUiUtils.dpToPx(context, 16f),
                    strokeWidthPx = strokeWidthPx,
                    strokeColor = colors.cardBorderColor
                )
                ivHeaderIcon.setImageResource(customIconRes)
            } else {
                flHeaderIcon.background = SmartRateUiUtils.createRoundedRectDrawable(
                    fillColor = colors.headerIconBackgroundColor,
                    cornerRadiusPx = SmartRateUiUtils.dpToPx(context, 18f)
                )
                val starPadding = SmartRateUiUtils.dpToPx(context, 14f).roundToInt()
                ivHeaderIcon.setPadding(starPadding, starPadding, starPadding, starPadding)
                ivHeaderIcon.scaleType = ImageView.ScaleType.CENTER_INSIDE
                ivHeaderIcon.clipToOutline = false
                ivHeaderIcon.background = null
                ivHeaderIcon.setImageResource(R.drawable.srd_ic_rate_star)
                ivHeaderIcon.setColorFilter(colors.headerIconTintColor)
            }
        } else {
            flHeaderIcon.visibility = View.GONE
        }

        if (config.style.centerHeader) {
            tvTitle.gravity = Gravity.CENTER_HORIZONTAL
            tvTitle.textAlignment = View.TEXT_ALIGNMENT_CENTER
            tvMessage.gravity = Gravity.CENTER_HORIZONTAL
            tvMessage.textAlignment = View.TEXT_ALIGNMENT_CENTER
        } else {
            tvTitle.gravity = Gravity.START
            tvTitle.textAlignment = View.TEXT_ALIGNMENT_VIEW_START
            tvMessage.gravity = Gravity.START
            tvMessage.textAlignment = View.TEXT_ALIGNMENT_VIEW_START
            tvMessage.setPaddingRelative(0, 0, 0, 0)
        }

        tvTitle.text = config.titleText
        tvTitle.setTextColor(colors.titleColor)
        tvMessage.text = config.messageText
        tvMessage.setTextColor(colors.messageColor)

        btnRate.text = config.btnRateText
        btnRate.setTextColor(colors.onAccentColor)
        btnRate.background = SmartRateUiUtils.createRoundedButtonDrawable(
            fillColor = colors.accentColor,
            rippleBaseColor = colors.onAccentColor,
            cornerRadiusPx = buttonRadiusPx
        )

        btnFeedback.text = config.btnFeedbackText
        btnFeedback.setTextColor(colors.feedbackButtonTextColor)
        btnFeedback.background = SmartRateUiUtils.createRoundedButtonDrawable(
            fillColor = colors.secondaryButtonColor,
            rippleBaseColor = colors.feedbackButtonTextColor,
            cornerRadiusPx = buttonRadiusPx,
            strokeWidthPx = if (config.style.outlinedFeedbackButton) strokeWidthPx else 0,
            strokeColor = if (config.style.outlinedFeedbackButton) colors.dividerColor else Color.TRANSPARENT
        )

        btnLater.text = config.btnLaterText
        btnLater.setTextColor(colors.secondaryButtonTextColor)
        btnLater.background = SmartRateUiUtils.createRoundedButtonDrawable(
            fillColor = Color.TRANSPARENT,
            rippleBaseColor = colors.secondaryButtonTextColor,
            cornerRadiusPx = buttonRadiusPx
        )

        btnRate.setOnClickListener { onRateTap() }
        btnLater.setOnClickListener { onLaterTap() }

        if (config.supportEmail.isNotBlank()) {
            btnFeedback.visibility = View.VISIBLE
            btnFeedback.setOnClickListener { onFeedbackTap() }
        } else {
            btnFeedback.visibility = View.GONE
        }

        if (config.promoApps.isNotEmpty()) {
            layoutPromo.visibility = View.VISIBLE
            vPromoDivider.setBackgroundColor(colors.dividerColor)
            tvPromoHeader.text = config.promoHeaderText
            tvPromoHeader.setTextColor(colors.promoHeaderColor)
            rvPromo.layoutManager = LinearLayoutManager(context)
            rvPromo.adapter = PromoAdapter(
                items = config.promoApps,
                colors = colors,
                buttonCornerRadiusPx = promoButtonRadiusPx,
                defaultActionText = config.promoActionText,
                imageLoader = config.promoImageLoader ?: DefaultPromoImageLoader,
                onPromoClick = config.onPromoClicked
            )
        } else {
            layoutPromo.visibility = View.GONE
        }
    }
}
