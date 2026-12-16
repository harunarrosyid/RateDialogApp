package com.harunarrosyid.smartratedialog

import androidx.annotation.ColorInt

/**
 * Optional visual customization for the SmartRate bottom sheet.
 * Any null color falls back to the host app's Material / DayNight theme colors.
 */
data class SmartRateStyle(
    @param:ColorInt @get:ColorInt val accentColor: Int? = null,
    @param:ColorInt @get:ColorInt val onAccentColor: Int? = null,
    @param:ColorInt @get:ColorInt val surfaceColor: Int? = null,
    @param:ColorInt @get:ColorInt val titleColor: Int? = null,
    @param:ColorInt @get:ColorInt val messageColor: Int? = null,
    @param:ColorInt @get:ColorInt val secondaryButtonColor: Int? = null,
    @param:ColorInt @get:ColorInt val secondaryButtonTextColor: Int? = null,
    @param:ColorInt @get:ColorInt val feedbackButtonTextColor: Int? = null,
    @param:ColorInt @get:ColorInt val dividerColor: Int? = null,
    @param:ColorInt @get:ColorInt val dragHandleColor: Int? = null,
    @param:ColorInt @get:ColorInt val headerIconBackgroundColor: Int? = null,
    @param:ColorInt @get:ColorInt val headerIconTintColor: Int? = null,
    @param:ColorInt @get:ColorInt val promoHeaderColor: Int? = null,
    @param:ColorInt @get:ColorInt val promoCardBackgroundColor: Int? = null,
    @param:ColorInt @get:ColorInt val cardBorderColor: Int? = null,
    @param:ColorInt @get:ColorInt val promoTitleColor: Int? = null,
    @param:ColorInt @get:ColorInt val promoDescriptionColor: Int? = null,
    @param:ColorInt @get:ColorInt val promoButtonColor: Int? = null,
    @param:ColorInt @get:ColorInt val onPromoButtonColor: Int? = null,
    val sheetCornerRadiusDp: Float = 28f,
    val buttonCornerRadiusDp: Float = 14f,
    val promoButtonCornerRadiusDp: Float = 18f,
    val showDragHandle: Boolean = true,
    val showHeaderIcon: Boolean = true,
    val centerHeader: Boolean = true,
    val outlinedFeedbackButton: Boolean = true
) {
    class Builder {
        @ColorInt private var accentColor: Int? = null
        @ColorInt private var onAccentColor: Int? = null
        @ColorInt private var surfaceColor: Int? = null
        @ColorInt private var titleColor: Int? = null
        @ColorInt private var messageColor: Int? = null
        @ColorInt private var secondaryButtonColor: Int? = null
        @ColorInt private var secondaryButtonTextColor: Int? = null
        @ColorInt private var feedbackButtonTextColor: Int? = null
        @ColorInt private var dividerColor: Int? = null
        @ColorInt private var dragHandleColor: Int? = null
        @ColorInt private var headerIconBackgroundColor: Int? = null
        @ColorInt private var headerIconTintColor: Int? = null
        @ColorInt private var promoHeaderColor: Int? = null
        @ColorInt private var promoCardBackgroundColor: Int? = null
        @ColorInt private var cardBorderColor: Int? = null
        @ColorInt private var promoTitleColor: Int? = null
        @ColorInt private var promoDescriptionColor: Int? = null
        @ColorInt private var promoButtonColor: Int? = null
        @ColorInt private var onPromoButtonColor: Int? = null
        private var sheetCornerRadiusDp: Float = 28f
        private var buttonCornerRadiusDp: Float = 14f
        private var promoButtonCornerRadiusDp: Float = 18f
        private var showDragHandle: Boolean = true
        private var showHeaderIcon: Boolean = true
        private var centerHeader: Boolean = true
        private var outlinedFeedbackButton: Boolean = true

        fun accentColor(@ColorInt color: Int?) = apply { accentColor = color }
        fun onAccentColor(@ColorInt color: Int?) = apply { onAccentColor = color }
        fun surfaceColor(@ColorInt color: Int?) = apply { surfaceColor = color }
        fun titleColor(@ColorInt color: Int?) = apply { titleColor = color }
        fun messageColor(@ColorInt color: Int?) = apply { messageColor = color }
        fun secondaryButtonColor(@ColorInt color: Int?) = apply { secondaryButtonColor = color }
        fun secondaryButtonTextColor(@ColorInt color: Int?) = apply { secondaryButtonTextColor = color }
        fun feedbackButtonTextColor(@ColorInt color: Int?) = apply { feedbackButtonTextColor = color }
        fun dividerColor(@ColorInt color: Int?) = apply { dividerColor = color }
        fun dragHandleColor(@ColorInt color: Int?) = apply { dragHandleColor = color }
        fun headerIconBackgroundColor(@ColorInt color: Int?) = apply { headerIconBackgroundColor = color }
        fun headerIconTintColor(@ColorInt color: Int?) = apply { headerIconTintColor = color }
        fun promoHeaderColor(@ColorInt color: Int?) = apply { promoHeaderColor = color }
        fun promoCardBackgroundColor(@ColorInt color: Int?) = apply { promoCardBackgroundColor = color }
        fun cardBorderColor(@ColorInt color: Int?) = apply { cardBorderColor = color }
        fun promoTitleColor(@ColorInt color: Int?) = apply { promoTitleColor = color }
        fun promoDescriptionColor(@ColorInt color: Int?) = apply { promoDescriptionColor = color }
        fun promoButtonColor(@ColorInt color: Int?) = apply { promoButtonColor = color }
        fun onPromoButtonColor(@ColorInt color: Int?) = apply { onPromoButtonColor = color }
        fun sheetCornerRadiusDp(dp: Float) = apply { sheetCornerRadiusDp = dp }
        fun buttonCornerRadiusDp(dp: Float) = apply { buttonCornerRadiusDp = dp }
        fun promoButtonCornerRadiusDp(dp: Float) = apply { promoButtonCornerRadiusDp = dp }
        fun showDragHandle(show: Boolean) = apply { showDragHandle = show }
        fun showHeaderIcon(show: Boolean) = apply { showHeaderIcon = show }
        fun centerHeader(center: Boolean) = apply { centerHeader = center }
        fun outlinedFeedbackButton(outlined: Boolean) = apply { outlinedFeedbackButton = outlined }

        fun build(): SmartRateStyle = SmartRateStyle(
            accentColor = accentColor,
            onAccentColor = onAccentColor,
            surfaceColor = surfaceColor,
            titleColor = titleColor,
            messageColor = messageColor,
            secondaryButtonColor = secondaryButtonColor,
            secondaryButtonTextColor = secondaryButtonTextColor,
            feedbackButtonTextColor = feedbackButtonTextColor,
            dividerColor = dividerColor,
            dragHandleColor = dragHandleColor,
            headerIconBackgroundColor = headerIconBackgroundColor,
            headerIconTintColor = headerIconTintColor,
            promoHeaderColor = promoHeaderColor,
            promoCardBackgroundColor = promoCardBackgroundColor,
            cardBorderColor = cardBorderColor,
            promoTitleColor = promoTitleColor,
            promoDescriptionColor = promoDescriptionColor,
            promoButtonColor = promoButtonColor,
            onPromoButtonColor = onPromoButtonColor,
            sheetCornerRadiusDp = sheetCornerRadiusDp,
            buttonCornerRadiusDp = buttonCornerRadiusDp,
            promoButtonCornerRadiusDp = promoButtonCornerRadiusDp,
            showDragHandle = showDragHandle,
            showHeaderIcon = showHeaderIcon,
            centerHeader = centerHeader,
            outlinedFeedbackButton = outlinedFeedbackButton
        )
    }
}
