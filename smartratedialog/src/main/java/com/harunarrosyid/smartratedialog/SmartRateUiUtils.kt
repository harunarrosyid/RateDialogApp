package com.harunarrosyid.smartratedialog

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.util.TypedValue
import androidx.annotation.AttrRes
import androidx.annotation.ColorInt
import androidx.annotation.ColorRes
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import com.google.android.material.color.MaterialColors

internal data class ResolvedSmartRateColors(
    @param:ColorInt @get:ColorInt val surfaceColor: Int,
    @param:ColorInt @get:ColorInt val titleColor: Int,
    @param:ColorInt @get:ColorInt val messageColor: Int,
    @param:ColorInt @get:ColorInt val accentColor: Int,
    @param:ColorInt @get:ColorInt val onAccentColor: Int,
    @param:ColorInt @get:ColorInt val secondaryButtonColor: Int,
    @param:ColorInt @get:ColorInt val secondaryButtonTextColor: Int,
    @param:ColorInt @get:ColorInt val feedbackButtonTextColor: Int,
    @param:ColorInt @get:ColorInt val dividerColor: Int,
    @param:ColorInt @get:ColorInt val dragHandleColor: Int,
    @param:ColorInt @get:ColorInt val headerIconBackgroundColor: Int,
    @param:ColorInt @get:ColorInt val headerIconTintColor: Int,
    @param:ColorInt @get:ColorInt val promoHeaderColor: Int,
    @param:ColorInt @get:ColorInt val promoCardBackgroundColor: Int,
    @param:ColorInt @get:ColorInt val cardBorderColor: Int,
    @param:ColorInt @get:ColorInt val promoTitleColor: Int,
    @param:ColorInt @get:ColorInt val promoDescriptionColor: Int,
    @param:ColorInt @get:ColorInt val promoButtonColor: Int,
    @param:ColorInt @get:ColorInt val onPromoButtonColor: Int,
    @param:ColorInt @get:ColorInt val inputBackgroundColor: Int,
    @param:ColorInt @get:ColorInt val inputBorderColor: Int,
    @param:ColorInt @get:ColorInt val chipSelectedBackgroundColor: Int,
    @param:ColorInt @get:ColorInt val chipSelectedTextColor: Int,
    @param:ColorInt @get:ColorInt val errorColor: Int
)

internal object SmartRateUiUtils {

    private const val DARK_TEXT_COLOR = 0xFF1C1B1F.toInt()
    private const val LIGHT_TEXT_COLOR = Color.WHITE
    private const val MIN_CONTRAST_RATIO = 4.5

    fun resolveColors(context: Context, style: SmartRateStyle): ResolvedSmartRateColors {
        val surfaceColor = style.surfaceColor ?: resolveAttrOrFallback(
            context,
            com.google.android.material.R.attr.colorSurface,
            R.color.srd_surface
        )

        val defaultOnSurface = resolveAttrOrFallback(
            context,
            com.google.android.material.R.attr.colorOnSurface,
            R.color.srd_on_surface
        )
        val defaultOnSurfaceVariant = resolveAttrOrFallback(
            context,
            com.google.android.material.R.attr.colorOnSurfaceVariant,
            R.color.srd_on_surface_variant
        )

        val titleColor = style.titleColor ?: if (style.surfaceColor != null) {
            ensureReadableOn(defaultOnSurface, surfaceColor)
        } else {
            defaultOnSurface
        }

        val messageColor = style.messageColor ?: if (style.surfaceColor != null) {
            ColorUtils.setAlphaComponent(ensureReadableOn(defaultOnSurfaceVariant, surfaceColor), 215)
        } else {
            defaultOnSurfaceVariant
        }

        val accentColor = style.accentColor ?: resolveAttrOrFallback(
            context,
            androidx.appcompat.R.attr.colorPrimary,
            R.color.srd_primary
        )
        val themeOnPrimary = resolveAttrOrFallback(
            context,
            com.google.android.material.R.attr.colorOnPrimary,
            R.color.srd_on_primary
        )
        val onAccentColor = style.onAccentColor ?: if (style.accentColor != null) {
            pickContrastingColor(accentColor)
        } else {
            ensureReadableOn(themeOnPrimary, accentColor)
        }

        val secondaryButtonColor = style.secondaryButtonColor ?: Color.TRANSPARENT
        val secondaryButtonTextColor = style.secondaryButtonTextColor ?: messageColor

        val feedbackButtonTextColor = style.feedbackButtonTextColor ?: titleColor

        val dividerColor = style.dividerColor ?: ColorUtils.setAlphaComponent(
            resolveAttrOrFallback(
                context,
                com.google.android.material.R.attr.colorOutlineVariant,
                R.color.srd_divider
            ),
            165
        )

        val dragHandleColor = style.dragHandleColor ?: ColorUtils.setAlphaComponent(
            messageColor,
            90
        )

        // Hero star badge: tinted container when accent contrasts with surface, solid accent badge otherwise
        val accentContrastOnSurface = ColorUtils.calculateContrast(
            ColorUtils.setAlphaComponent(accentColor, 255),
            ColorUtils.setAlphaComponent(surfaceColor, 255)
        )
        val headerIconBackgroundColor = style.headerIconBackgroundColor ?: if (accentContrastOnSurface >= 2.6) {
            ColorUtils.setAlphaComponent(accentColor, 34)
        } else {
            accentColor
        }
        val headerIconTintColor = style.headerIconTintColor ?: if (accentContrastOnSurface >= 2.6) {
            accentColor
        } else {
            onAccentColor
        }

        val promoHeaderColor = style.promoHeaderColor ?: messageColor

        val promoCardBackgroundColor = style.promoCardBackgroundColor ?: resolveAttrOrFallback(
            context,
            com.google.android.material.R.attr.colorSurfaceContainerLow,
            R.color.srd_promo_card_bg
        )

        val cardBorderColor = style.cardBorderColor ?: ColorUtils.setAlphaComponent(dividerColor, 140)

        val promoTitleColor = style.promoTitleColor ?: if (style.promoCardBackgroundColor != null) {
            ensureReadableOn(defaultOnSurface, promoCardBackgroundColor)
        } else {
            titleColor
        }

        val promoDescriptionColor = style.promoDescriptionColor ?: if (style.promoCardBackgroundColor != null) {
            ColorUtils.setAlphaComponent(ensureReadableOn(defaultOnSurfaceVariant, promoCardBackgroundColor), 215)
        } else {
            messageColor
        }

        val promoButtonColor = style.promoButtonColor ?: accentColor
        val onPromoButtonColor = style.onPromoButtonColor ?: if (style.promoButtonColor != null || style.accentColor != null) {
            pickContrastingColor(promoButtonColor)
        } else {
            onAccentColor
        }

        val inputBackgroundColor = promoCardBackgroundColor
        val inputBorderColor = ColorUtils.setAlphaComponent(dividerColor, 200)

        val chipSelectedBackgroundColor = if (accentContrastOnSurface >= 2.6) {
            ColorUtils.setAlphaComponent(accentColor, 30)
        } else {
            accentColor
        }
        val chipSelectedTextColor = if (accentContrastOnSurface >= 2.6) {
            accentColor
        } else {
            onAccentColor
        }

        val isDarkSurface = ColorUtils.calculateLuminance(ColorUtils.setAlphaComponent(surfaceColor, 255)) < 0.35
        val fallbackError = if (isDarkSurface) 0xFFF2B8B5.toInt() else 0xFFB3261E.toInt()
        val errorColor = MaterialColors.getColor(
            context,
            androidx.appcompat.R.attr.colorError,
            fallbackError
        )

        return ResolvedSmartRateColors(
            surfaceColor = surfaceColor,
            titleColor = titleColor,
            messageColor = messageColor,
            accentColor = accentColor,
            onAccentColor = onAccentColor,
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
            inputBackgroundColor = inputBackgroundColor,
            inputBorderColor = inputBorderColor,
            chipSelectedBackgroundColor = chipSelectedBackgroundColor,
            chipSelectedTextColor = chipSelectedTextColor,
            errorColor = errorColor
        )
    }

    fun resolveAttrOrFallback(
        context: Context,
        @AttrRes attrRes: Int,
        @ColorRes fallbackColorRes: Int
    ): Int {
        val fallback = ContextCompat.getColor(context, fallbackColorRes)
        return MaterialColors.getColor(context, attrRes, fallback)
    }

    fun pickContrastingColor(@ColorInt background: Int): Int {
        return if (ColorUtils.calculateLuminance(background) > 0.45) {
            DARK_TEXT_COLOR
        } else {
            LIGHT_TEXT_COLOR
        }
    }

    private fun ensureReadableOn(@ColorInt candidate: Int, @ColorInt background: Int): Int {
        val opaqueBg = ColorUtils.setAlphaComponent(background, 255)
        val opaqueCandidate = ColorUtils.setAlphaComponent(candidate, 255)
        return if (ColorUtils.calculateContrast(opaqueCandidate, opaqueBg) >= MIN_CONTRAST_RATIO) {
            candidate
        } else {
            pickContrastingColor(opaqueBg)
        }
    }

    fun createRoundedButtonDrawable(
        @ColorInt fillColor: Int,
        @ColorInt rippleBaseColor: Int,
        cornerRadiusPx: Float,
        strokeWidthPx: Int = 0,
        @ColorInt strokeColor: Int = Color.TRANSPARENT
    ): Drawable {
        val contentDrawable = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = cornerRadiusPx
            setColor(fillColor)
            if (strokeWidthPx > 0) {
                setStroke(strokeWidthPx, strokeColor)
            }
        }
        val maskDrawable = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = cornerRadiusPx
            setColor(Color.WHITE)
        }
        val rippleColor = ColorStateList.valueOf(ColorUtils.setAlphaComponent(rippleBaseColor, 36))
        return RippleDrawable(rippleColor, contentDrawable, maskDrawable)
    }

    fun createTopRoundedSurfaceDrawable(
        @ColorInt surfaceColor: Int,
        topCornerRadiusPx: Float
    ): GradientDrawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadii = floatArrayOf(
                topCornerRadiusPx, topCornerRadiusPx,
                topCornerRadiusPx, topCornerRadiusPx,
                0f, 0f,
                0f, 0f
            )
            setColor(surfaceColor)
        }
    }

    fun createRoundedRectDrawable(
        @ColorInt fillColor: Int,
        cornerRadiusPx: Float,
        strokeWidthPx: Int = 0,
        @ColorInt strokeColor: Int = Color.TRANSPARENT
    ): GradientDrawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = cornerRadiusPx
            setColor(fillColor)
            if (strokeWidthPx > 0) {
                setStroke(strokeWidthPx, strokeColor)
            }
        }
    }

    fun createDashedOutlineButtonDrawable(
        @ColorInt fillColor: Int,
        @ColorInt rippleBaseColor: Int,
        cornerRadiusPx: Float,
        strokeWidthPx: Int,
        @ColorInt strokeColor: Int,
        dashWidthPx: Float,
        dashGapPx: Float
    ): Drawable {
        val contentDrawable = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = cornerRadiusPx
            setColor(fillColor)
            setStroke(strokeWidthPx, strokeColor, dashWidthPx, dashGapPx)
        }
        val maskDrawable = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = cornerRadiusPx
            setColor(Color.WHITE)
        }
        val rippleColor = ColorStateList.valueOf(ColorUtils.setAlphaComponent(rippleBaseColor, 32))
        return RippleDrawable(rippleColor, contentDrawable, maskDrawable)
    }

    fun dpToPx(context: Context, dp: Float): Float {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            dp.coerceAtLeast(0f),
            context.resources.displayMetrics
        )
    }
}
