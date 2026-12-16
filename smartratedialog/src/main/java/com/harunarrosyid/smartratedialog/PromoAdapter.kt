package com.harunarrosyid.smartratedialog

import android.content.Context
import android.content.Intent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.core.net.toUri
import androidx.recyclerview.widget.RecyclerView
import kotlin.math.roundToInt

internal class PromoAdapter(
    private val items: List<PromoItem>,
    private val colors: ResolvedSmartRateColors,
    private val buttonCornerRadiusPx: Float,
    private val defaultActionText: String,
    private val imageLoader: PromoImageLoader,
    private val onPromoClick: ((PromoItem) -> Unit)? = null
) : RecyclerView.Adapter<PromoAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val cardRoot: View = view.findViewById(R.id.promoCardRoot)
        val ivIcon: ImageView = view.findViewById(R.id.ivPromoIcon)
        val tvTitle: TextView = view.findViewById(R.id.tvPromoTitle)
        val tvDesc: TextView = view.findViewById(R.id.tvPromoDesc)
        val btnAction: Button = view.findViewById(R.id.btnPromoAction)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_promo_app, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        val context = holder.itemView.context

        holder.tvTitle.text = item.title
        holder.tvDesc.text = item.description
        holder.btnAction.text = item.actionText ?: defaultActionText
        holder.ivIcon.contentDescription = item.title
        holder.ivIcon.clipToOutline = true

        // Remove trailing spacing on the last card so bottom margin remains symmetrical
        val lp = holder.cardRoot.layoutParams as? ViewGroup.MarginLayoutParams
        if (lp != null) {
            val spacingPx = if (position == items.lastIndex) {
                0
            } else {
                SmartRateUiUtils.dpToPx(context, 10f).roundToInt()
            }
            if (lp.bottomMargin != spacingPx) {
                lp.bottomMargin = spacingPx
                holder.cardRoot.layoutParams = lp
            }
        }

        val cardRadius = SmartRateUiUtils.dpToPx(context, 16f)
        val strokePx = SmartRateUiUtils.dpToPx(context, 1f).roundToInt().coerceAtLeast(1)
        holder.cardRoot.background = SmartRateUiUtils.createRoundedButtonDrawable(
            fillColor = colors.promoCardBackgroundColor,
            rippleBaseColor = colors.promoTitleColor,
            cornerRadiusPx = cardRadius,
            strokeWidthPx = strokePx,
            strokeColor = colors.cardBorderColor
        )

        val iconRadius = SmartRateUiUtils.dpToPx(context, 12f)
        holder.ivIcon.background = SmartRateUiUtils.createRoundedRectDrawable(
            fillColor = colors.surfaceColor,
            cornerRadiusPx = iconRadius,
            strokeWidthPx = strokePx,
            strokeColor = colors.cardBorderColor
        )

        holder.tvTitle.setTextColor(colors.promoTitleColor)
        holder.tvDesc.setTextColor(colors.promoDescriptionColor)
        holder.btnAction.setTextColor(colors.onPromoButtonColor)
        holder.btnAction.background = SmartRateUiUtils.createRoundedButtonDrawable(
            fillColor = colors.promoButtonColor,
            rippleBaseColor = colors.onPromoButtonColor,
            cornerRadiusPx = buttonCornerRadiusPx
        )

        imageLoader.load(holder.ivIcon, item)

        val clickListener = View.OnClickListener {
            onPromoClick?.invoke(item)
            openPromoUrl(context, item.actionUrl)
        }
        holder.btnAction.setOnClickListener(clickListener)
        holder.itemView.setOnClickListener(clickListener)
    }

    override fun getItemCount(): Int = items.size

    private fun openPromoUrl(context: Context, rawUrl: String) {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return
        try {
            val intent = Intent(Intent.ACTION_VIEW, trimmed.toUri()).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            // Safely ignore malformed or unresolvable URLs so host app never crashes.
        }
    }
}
