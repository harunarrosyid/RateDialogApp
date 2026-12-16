package com.harunarrosyid.smartratedialog

import androidx.annotation.DrawableRes

/**
 * Represents a cross-promoted app item displayed inside the SmartRate bottom sheet.
 *
 * Supports either a local drawable resource ([iconRes]), a remote image URL ([iconUrl]),
 * or falls back to a lightweight built-in placeholder icon.
 */
data class PromoItem(
    val title: String,
    val description: String,
    val iconUrl: String? = null,
    val actionUrl: String,
    @param:DrawableRes @get:DrawableRes val iconRes: Int? = null,
    val actionText: String? = null
)
