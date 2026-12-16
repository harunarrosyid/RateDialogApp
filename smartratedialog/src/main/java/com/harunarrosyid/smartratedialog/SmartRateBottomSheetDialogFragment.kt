package com.harunarrosyid.smartratedialog

import android.app.Dialog
import android.content.Context
import android.content.DialogInterface
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.Editable
import android.text.TextWatcher
import android.text.format.Formatter
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.CheckBox
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.graphics.ColorUtils
import androidx.core.net.toUri
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.transition.AutoTransition
import androidx.transition.TransitionManager
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import kotlin.math.roundToInt

internal data class SmartRateSheetSession(
    val config: SmartRateConfig,
    val recordDismissals: Boolean,
    val startOnFeedbackStep: Boolean
)

internal object SmartRateSessionStore {
    private val sessions = ConcurrentHashMap<String, SmartRateSheetSession>()

    fun put(session: SmartRateSheetSession): String {
        val id = UUID.randomUUID().toString()
        sessions[id] = session
        return id
    }

    fun get(id: String?): SmartRateSheetSession? = id?.let { sessions[it] }

    fun remove(id: String?) {
        if (id != null) {
            sessions.remove(id)
        }
    }
}

class SmartRateBottomSheetDialogFragment : BottomSheetDialogFragment() {

    private enum class Step {
        RATE,
        FEEDBACK
    }

    private var sessionId: String? = null
    private var session: SmartRateSheetSession? = null

    private var currentStep: Step = Step.RATE
    private var selectedCategoryId: String? = null
    private var includeDeviceInfo: Boolean = true
    private var actionHandled: Boolean = false
    private var isCopyingAttachments: Boolean = false

    private val attachments = mutableListOf<CachedAttachment>()
    private val executor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())

    private lateinit var colors: ResolvedSmartRateColors
    private lateinit var rootLayout: LinearLayout
    private lateinit var layoutRateStep: LinearLayout
    private lateinit var layoutFeedbackStep: LinearLayout

    // Feedback form views
    private lateinit var btnFeedbackBack: ImageButton
    private lateinit var layoutCategoryGrid: LinearLayout
    private lateinit var layoutMessageBox: FrameLayout
    private lateinit var etFeedbackMessage: EditText
    private lateinit var tvFeedbackMessageError: TextView
    private lateinit var tvFeedbackAttachmentCount: TextView
    private lateinit var btnAddAttachment: LinearLayout
    private lateinit var tvAddAttachment: TextView
    private lateinit var layoutAttachmentList: LinearLayout
    private lateinit var cbIncludeDeviceInfo: CheckBox

    private val pickFilesLauncher = registerForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        handlePickedUris(uris)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        sessionId = arguments?.getString(ARG_SESSION_ID)
        session = SmartRateSessionStore.get(sessionId)

        val activeSession = session
        if (activeSession == null) {
            dismissAllowingStateLoss()
            return
        }

        if (savedInstanceState == null) {
            currentStep = if (activeSession.startOnFeedbackStep) Step.FEEDBACK else Step.RATE
            selectedCategoryId = activeSession.config.feedbackCategories.firstOrNull()?.id
            includeDeviceInfo = activeSession.config.includeDeviceInfoInEmail
        } else {
            currentStep = savedInstanceState.getString(KEY_STEP)
                ?.let { runCatching { Step.valueOf(it) }.getOrNull() }
                ?: Step.RATE
            selectedCategoryId = savedInstanceState.getString(KEY_SELECTED_CATEGORY_ID)
                ?: activeSession.config.feedbackCategories.firstOrNull()?.id
            includeDeviceInfo = savedInstanceState.getBoolean(
                KEY_INCLUDE_DEVICE_INFO,
                activeSession.config.includeDeviceInfoInEmail
            )
            restoreAttachments(savedInstanceState)
        }
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val dialog = super.onCreateDialog(savedInstanceState) as BottomSheetDialog
        dialog.window?.let { window ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                WindowCompat.setDecorFitsSystemWindows(window, false)
            } else {
                @Suppress("DEPRECATION")
                window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
            }
        }

        dialog.setOnShowListener { dialogInterface ->
            val sheetDialog = dialogInterface as? BottomSheetDialog ?: return@setOnShowListener
            val bottomSheetFrame = sheetDialog.findViewById<FrameLayout>(
                com.google.android.material.R.id.design_bottom_sheet
            ) ?: return@setOnShowListener
            bottomSheetFrame.setBackgroundColor(Color.TRANSPARENT)
            BottomSheetBehavior.from(bottomSheetFrame).apply {
                state = BottomSheetBehavior.STATE_EXPANDED
                skipCollapsed = true
                maxWidth = SmartRateUiUtils.dpToPx(requireContext(), MAX_SHEET_WIDTH_DP).roundToInt()
            }
        }

        dialog.onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    val activeSession = session
                    if (currentStep == Step.FEEDBACK && activeSession != null && !activeSession.startOnFeedbackStep) {
                        switchToStep(Step.RATE)
                    } else {
                        isEnabled = false
                        dialog.onBackPressedDispatcher.onBackPressed()
                    }
                }
            }
        )

        return dialog
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return inflater.inflate(R.layout.dialog_bottom_smart_rate, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val activeSession = session ?: run {
            dismissAllowingStateLoss()
            return
        }

        val context = requireContext()
        val config = activeSession.config
        val tracker = SmartRateTracker(context, config.prefsName)
        colors = SmartRateUiUtils.resolveColors(context, config.style)

        rootLayout = view.findViewById(R.id.srdRoot)
        layoutRateStep = view.findViewById(R.id.layoutRateStep)
        layoutFeedbackStep = view.findViewById(R.id.layoutFeedbackStep)

        val sheetRadiusPx = SmartRateUiUtils.dpToPx(context, config.style.sheetCornerRadiusDp)
        rootLayout.background = SmartRateUiUtils.createTopRoundedSurfaceDrawable(
            surfaceColor = colors.surfaceColor,
            topCornerRadiusPx = sheetRadiusPx
        )

        val dragHandle = view.findViewById<View>(R.id.vDragHandle)
        dragHandle.visibility = if (config.style.showDragHandle) View.VISIBLE else View.GONE
        dragHandle.background = SmartRateUiUtils.createRoundedRectDrawable(
            fillColor = colors.dragHandleColor,
            cornerRadiusPx = SmartRateUiUtils.dpToPx(context, 2f)
        )

        val baseBottomPadding = rootLayout.paddingBottom
        ViewCompat.setOnApplyWindowInsetsListener(rootLayout) { v, insets ->
            val bottomInsets = insets.getInsets(
                WindowInsetsCompat.Type.navigationBars() or
                    WindowInsetsCompat.Type.displayCutout() or
                    WindowInsetsCompat.Type.ime()
            )
            v.setPaddingRelative(
                v.paddingStart,
                v.paddingTop,
                v.paddingEnd,
                baseBottomPadding + bottomInsets.bottom
            )
            insets
        }

        bindRateStep(view, context, config, tracker, activeSession.recordDismissals)
        bindFeedbackStep(view, context, config, tracker, activeSession)
        applyStepVisibility(animated = false)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(KEY_STEP, currentStep.name)
        outState.putString(KEY_SELECTED_CATEGORY_ID, selectedCategoryId)
        outState.putBoolean(KEY_INCLUDE_DEVICE_INFO, includeDeviceInfo)
        outState.putStringArrayList(KEY_ATTACHMENT_PATHS, ArrayList(attachments.map { it.filePath }))
        outState.putStringArrayList(KEY_ATTACHMENT_URIS, ArrayList(attachments.map { it.contentUri.toString() }))
        outState.putStringArrayList(KEY_ATTACHMENT_NAMES, ArrayList(attachments.map { it.displayName }))
        outState.putStringArrayList(KEY_ATTACHMENT_MIMES, ArrayList(attachments.map { it.mimeType }))
        outState.putLongArray(KEY_ATTACHMENT_SIZES, attachments.map { it.sizeBytes }.toLongArray())
    }

    override fun onCancel(dialog: DialogInterface) {
        super.onCancel(dialog)
        val activeSession = session ?: return
        if (!actionHandled && activeSession.recordDismissals) {
            context?.let { SmartRateTracker(it, activeSession.config.prefsName).recordDismissal() }
        }
    }

    override fun onDismiss(dialog: DialogInterface) {
        super.onDismiss(dialog)
        session?.config?.onDismissed?.invoke()
    }

    override fun onDestroy() {
        super.onDestroy()
        executor.shutdownNow()
        if (isRemoving || activity?.isFinishing == true) {
            SmartRateSessionStore.remove(sessionId)
        }
    }

    private fun bindRateStep(
        view: View,
        context: Context,
        config: SmartRateConfig,
        tracker: SmartRateTracker,
        recordDismissals: Boolean
    ) {
        SmartRateViewBinder.bindRateStep(
            view = view,
            context = context,
            config = config,
            colors = colors,
            onRateTap = {
                actionHandled = true
                tracker.markRated()
                config.onRateClicked?.invoke()
                dismissAllowingStateLoss()
                SmartRate.launchReview(context, config.packageName, config.reviewMode)
            },
            onFeedbackTap = {
                if (config.enableFeedbackForm) {
                    switchToStep(Step.FEEDBACK)
                } else {
                    actionHandled = true
                    if (recordDismissals) {
                        tracker.recordDismissal()
                    }
                    config.onFeedbackClicked?.invoke()
                    dismissAllowingStateLoss()
                    SmartRate.sendFeedbackEmail(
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
            },
            onLaterTap = {
                actionHandled = true
                if (recordDismissals) {
                    tracker.recordDismissal()
                }
                config.onLaterClicked?.invoke()
                dismissAllowingStateLoss()
            }
        )
    }

    private fun bindFeedbackStep(
        view: View,
        context: Context,
        config: SmartRateConfig,
        tracker: SmartRateTracker,
        activeSession: SmartRateSheetSession
    ) {
        btnFeedbackBack = view.findViewById(R.id.btnFeedbackBack)
        val btnFeedbackClose = view.findViewById<ImageButton>(R.id.btnFeedbackClose)
        val tvFeedbackTitle = view.findViewById<TextView>(R.id.tvFeedbackTitle)
        val tvFeedbackSubtitle = view.findViewById<TextView>(R.id.tvFeedbackSubtitle)
        val layoutFeedbackCategories = view.findViewById<LinearLayout>(R.id.layoutFeedbackCategories)
        val tvFeedbackCategoryLabel = view.findViewById<TextView>(R.id.tvFeedbackCategoryLabel)
        layoutCategoryGrid = view.findViewById(R.id.layoutCategoryGrid)
        val tvFeedbackMessageLabel = view.findViewById<TextView>(R.id.tvFeedbackMessageLabel)
        layoutMessageBox = view.findViewById(R.id.layoutMessageBox)
        etFeedbackMessage = view.findViewById(R.id.etFeedbackMessage)
        tvFeedbackMessageError = view.findViewById(R.id.tvFeedbackMessageError)
        val tvFeedbackAttachmentLabel = view.findViewById<TextView>(R.id.tvFeedbackAttachmentLabel)
        tvFeedbackAttachmentCount = view.findViewById(R.id.tvFeedbackAttachmentCount)
        btnAddAttachment = view.findViewById(R.id.btnAddAttachment)
        val ivAddAttachment = view.findViewById<ImageView>(R.id.ivAddAttachment)
        tvAddAttachment = view.findViewById(R.id.tvAddAttachment)
        layoutAttachmentList = view.findViewById(R.id.layoutAttachmentList)
        val layoutDeviceInfoRow = view.findViewById<LinearLayout>(R.id.layoutDeviceInfoRow)
        cbIncludeDeviceInfo = view.findViewById(R.id.cbIncludeDeviceInfo)
        val tvIncludeDeviceInfo = view.findViewById<TextView>(R.id.tvIncludeDeviceInfo)
        val btnSendFeedback = view.findViewById<LinearLayout>(R.id.btnSendFeedback)
        val ivSendFeedback = view.findViewById<ImageView>(R.id.ivSendFeedback)
        val tvSendFeedback = view.findViewById<TextView>(R.id.tvSendFeedback)

        val buttonRadiusPx = SmartRateUiUtils.dpToPx(context, config.style.buttonCornerRadiusDp)
        val iconCircleRadiusPx = SmartRateUiUtils.dpToPx(context, 18f)

        // Symmetrical top bar: keep invisible 36dp back slot when opened directly
        btnFeedbackBack.visibility = if (activeSession.startOnFeedbackStep) View.INVISIBLE else View.VISIBLE
        btnFeedbackBack.isEnabled = !activeSession.startOnFeedbackStep
        btnFeedbackBack.setColorFilter(colors.titleColor)
        btnFeedbackBack.background = SmartRateUiUtils.createRoundedButtonDrawable(
            fillColor = Color.TRANSPARENT,
            rippleBaseColor = colors.titleColor,
            cornerRadiusPx = iconCircleRadiusPx
        )
        btnFeedbackBack.setOnClickListener {
            switchToStep(Step.RATE)
        }

        btnFeedbackClose.setColorFilter(colors.messageColor)
        btnFeedbackClose.background = SmartRateUiUtils.createRoundedButtonDrawable(
            fillColor = Color.TRANSPARENT,
            rippleBaseColor = colors.titleColor,
            cornerRadiusPx = iconCircleRadiusPx
        )
        btnFeedbackClose.setOnClickListener {
            if (!actionHandled && activeSession.recordDismissals) {
                tracker.recordDismissal()
            }
            actionHandled = true
            dismissAllowingStateLoss()
        }

        tvFeedbackTitle.text = config.feedbackFormTitle
        tvFeedbackTitle.setTextColor(colors.titleColor)
        if (config.feedbackFormSubtitle.isBlank()) {
            tvFeedbackSubtitle.visibility = View.GONE
        } else {
            tvFeedbackSubtitle.visibility = View.VISIBLE
            tvFeedbackSubtitle.text = config.feedbackFormSubtitle
            tvFeedbackSubtitle.setTextColor(colors.messageColor)
        }

        // Category selector
        if (config.feedbackCategories.isEmpty()) {
            layoutFeedbackCategories.visibility = View.GONE
        } else {
            layoutFeedbackCategories.visibility = View.VISIBLE
            tvFeedbackCategoryLabel.text = config.feedbackCategoryLabel
            tvFeedbackCategoryLabel.setTextColor(colors.messageColor)
            renderCategoryGrid(context, config)
        }

        // Message input
        tvFeedbackMessageLabel.text = config.feedbackMessageLabel
        tvFeedbackMessageLabel.setTextColor(colors.messageColor)
        etFeedbackMessage.setTextColor(colors.titleColor)
        etFeedbackMessage.setHintTextColor(ColorUtils.setAlphaComponent(colors.messageColor, 155))
        updateMessageHint(config)
        updateMessageBoxStroke(focused = false, hasError = false)

        tvFeedbackMessageError.text = config.feedbackMessageRequiredError
        tvFeedbackMessageError.setTextColor(colors.errorColor)

        etFeedbackMessage.setOnFocusChangeListener { _, hasFocus ->
            val hasError = tvFeedbackMessageError.visibility == View.VISIBLE
            updateMessageBoxStroke(focused = hasFocus, hasError = hasError)
        }
        etFeedbackMessage.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                if (tvFeedbackMessageError.visibility == View.VISIBLE && !s.isNullOrBlank()) {
                    tvFeedbackMessageError.visibility = View.GONE
                    updateMessageBoxStroke(focused = etFeedbackMessage.hasFocus(), hasError = false)
                }
            }
            override fun afterTextChanged(s: Editable?) = Unit
        })

        // Attachments section
        val maxAttachments = config.feedbackMaxAttachments.coerceAtLeast(0)
        val layoutAttachmentHeader = view.findViewById<View>(R.id.layoutAttachmentHeader)
        if (maxAttachments == 0) {
            layoutAttachmentHeader.visibility = View.GONE
            btnAddAttachment.visibility = View.GONE
            layoutAttachmentList.visibility = View.GONE
        } else {
            layoutAttachmentHeader.visibility = View.VISIBLE
            btnAddAttachment.visibility = View.VISIBLE
            tvFeedbackAttachmentLabel.text = config.feedbackAttachmentLabel
            tvFeedbackAttachmentLabel.setTextColor(colors.messageColor)
            tvFeedbackAttachmentCount.setTextColor(colors.messageColor)

            ivAddAttachment.setColorFilter(colors.accentColor)
            tvAddAttachment.text = config.feedbackAddAttachmentText
            tvAddAttachment.setTextColor(colors.titleColor)

            val strokePx = SmartRateUiUtils.dpToPx(context, 1.25f).roundToInt().coerceAtLeast(1)
            btnAddAttachment.background = SmartRateUiUtils.createDashedOutlineButtonDrawable(
                fillColor = colors.inputBackgroundColor,
                rippleBaseColor = colors.accentColor,
                cornerRadiusPx = buttonRadiusPx,
                strokeWidthPx = strokePx,
                strokeColor = colors.inputBorderColor,
                dashWidthPx = SmartRateUiUtils.dpToPx(context, 5f),
                dashGapPx = SmartRateUiUtils.dpToPx(context, 4f)
            )
            btnAddAttachment.setOnClickListener {
                if (isCopyingAttachments) return@setOnClickListener
                if (attachments.size >= maxAttachments) {
                    val msg = runCatching {
                        String.format(config.feedbackMaxAttachmentsReachedMessage, maxAttachments)
                    }.getOrDefault(config.feedbackMaxAttachmentsReachedMessage)
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                val mimeTypes = config.feedbackAttachmentMimeTypes
                    .filter { it.isNotBlank() }
                    .ifEmpty { listOf("*/*") }
                    .toTypedArray()
                pickFilesLauncher.launch(mimeTypes)
            }
            renderAttachmentList(context, config)
        }

        // Device info checkbox
        cbIncludeDeviceInfo.isChecked = includeDeviceInfo
        cbIncludeDeviceInfo.buttonTintList = android.content.res.ColorStateList.valueOf(colors.accentColor)
        tvIncludeDeviceInfo.text = config.feedbackIncludeDeviceInfoLabel
        tvIncludeDeviceInfo.setTextColor(colors.messageColor)
        layoutDeviceInfoRow.background = SmartRateUiUtils.createRoundedButtonDrawable(
            fillColor = Color.TRANSPARENT,
            rippleBaseColor = colors.titleColor,
            cornerRadiusPx = SmartRateUiUtils.dpToPx(context, 10f)
        )
        layoutDeviceInfoRow.setOnClickListener {
            includeDeviceInfo = !includeDeviceInfo
            cbIncludeDeviceInfo.isChecked = includeDeviceInfo
        }

        // Primary Submit button
        ivSendFeedback.setColorFilter(colors.onAccentColor)
        tvSendFeedback.text = config.feedbackSendButtonText
        tvSendFeedback.setTextColor(colors.onAccentColor)
        btnSendFeedback.background = SmartRateUiUtils.createRoundedButtonDrawable(
            fillColor = colors.accentColor,
            rippleBaseColor = colors.onAccentColor,
            cornerRadiusPx = buttonRadiusPx
        )
        btnSendFeedback.setOnClickListener {
            submitFeedbackForm(context, config, tracker, activeSession.recordDismissals)
        }
    }

    private fun renderCategoryGrid(context: Context, config: SmartRateConfig) {
        layoutCategoryGrid.removeAllViews()
        val categories = config.feedbackCategories
        if (categories.isEmpty()) return

        val pillRadiusPx = SmartRateUiUtils.dpToPx(context, 12f)
        val normalStrokePx = SmartRateUiUtils.dpToPx(context, 1f).roundToInt().coerceAtLeast(1)
        val selectedStrokePx = SmartRateUiUtils.dpToPx(context, 1.5f).roundToInt().coerceAtLeast(1)
        val colGapPx = SmartRateUiUtils.dpToPx(context, 10f).roundToInt()
        val rowGapPx = SmartRateUiUtils.dpToPx(context, 10f).roundToInt()

        val rows = categories.chunked(2)
        val inflater = LayoutInflater.from(context)

        for ((rowIndex, rowItems) in rows.withIndex()) {
            val rowLayout = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    if (rowIndex < rows.lastIndex) bottomMargin = rowGapPx
                }
            }

            for ((colIndex, category) in rowItems.withIndex()) {
                val pillView = inflater.inflate(R.layout.item_feedback_category, rowLayout, false)
                val pillLp = (pillView.layoutParams as LinearLayout.LayoutParams).apply {
                    if (colIndex > 0) marginStart = colGapPx
                }
                pillView.layoutParams = pillLp

                val ivCheck = pillView.findViewById<ImageView>(R.id.ivCategoryCheck)
                val tvLabel = pillView.findViewById<TextView>(R.id.tvCategoryLabel)
                val isSelected = category.id == selectedCategoryId

                tvLabel.text = category.label
                if (isSelected) {
                    ivCheck.visibility = View.VISIBLE
                    ivCheck.setColorFilter(colors.chipSelectedTextColor)
                    tvLabel.setTextColor(colors.chipSelectedTextColor)
                    tvLabel.setTypeface(tvLabel.typeface, android.graphics.Typeface.BOLD)
                    pillView.background = SmartRateUiUtils.createRoundedButtonDrawable(
                        fillColor = colors.chipSelectedBackgroundColor,
                        rippleBaseColor = colors.accentColor,
                        cornerRadiusPx = pillRadiusPx,
                        strokeWidthPx = selectedStrokePx,
                        strokeColor = colors.accentColor
                    )
                } else {
                    ivCheck.visibility = View.GONE
                    tvLabel.setTextColor(colors.messageColor)
                    tvLabel.setTypeface(null, android.graphics.Typeface.NORMAL)
                    pillView.background = SmartRateUiUtils.createRoundedButtonDrawable(
                        fillColor = colors.inputBackgroundColor,
                        rippleBaseColor = colors.accentColor,
                        cornerRadiusPx = pillRadiusPx,
                        strokeWidthPx = normalStrokePx,
                        strokeColor = colors.inputBorderColor
                    )
                }

                pillView.setOnClickListener {
                    if (selectedCategoryId != category.id) {
                        selectedCategoryId = category.id
                        updateMessageHint(config)
                        renderCategoryGrid(context, config)
                    }
                }

                rowLayout.addView(pillView)
            }

            layoutCategoryGrid.addView(rowLayout)
        }
    }

    private fun updateMessageHint(config: SmartRateConfig) {
        val selected = config.feedbackCategories.firstOrNull { it.id == selectedCategoryId }
        etFeedbackMessage.hint = selected?.messageHint ?: config.feedbackMessageHint
    }

    private fun updateMessageBoxStroke(focused: Boolean, hasError: Boolean) {
        val context = context ?: return
        val radiusPx = SmartRateUiUtils.dpToPx(context, configRadiusDp())
        val strokePx = SmartRateUiUtils.dpToPx(context, if (focused || hasError) 1.5f else 1f)
            .roundToInt()
            .coerceAtLeast(1)
        val strokeColor = when {
            hasError -> colors.errorColor
            focused -> colors.accentColor
            else -> colors.inputBorderColor
        }
        layoutMessageBox.background = SmartRateUiUtils.createRoundedRectDrawable(
            fillColor = colors.inputBackgroundColor,
            cornerRadiusPx = radiusPx,
            strokeWidthPx = strokePx,
            strokeColor = strokeColor
        )
    }

    private fun configRadiusDp(): Float {
        return session?.config?.style?.buttonCornerRadiusDp ?: 14f
    }

    private fun handlePickedUris(uris: List<Uri>) {
        if (uris.isEmpty()) return
        val context = context ?: return
        val config = session?.config ?: return

        val maxCount = config.feedbackMaxAttachments.coerceAtLeast(0)
        val remainingSlots = (maxCount - attachments.size).coerceAtLeast(0)
        if (remainingSlots == 0) {
            val msg = runCatching {
                String.format(config.feedbackMaxAttachmentsReachedMessage, maxCount)
            }.getOrDefault(config.feedbackMaxAttachmentsReachedMessage)
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            return
        }

        val urisToProcess = if (uris.size > remainingSlots) {
            val msg = runCatching {
                String.format(config.feedbackMaxAttachmentsReachedMessage, maxCount)
            }.getOrDefault(config.feedbackMaxAttachmentsReachedMessage)
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            uris.take(remainingSlots)
        } else {
            uris
        }

        isCopyingAttachments = true
        btnAddAttachment.alpha = 0.6f
        val currentBytes = attachments.sumOf { it.sizeBytes }
        val appContext = context.applicationContext

        executor.execute {
            val result = FeedbackAttachmentHelper.copyUrisToCache(
                context = appContext,
                uris = urisToProcess,
                currentTotalBytes = currentBytes,
                maxTotalBytes = config.feedbackMaxAttachmentSizeBytes
            )
            mainHandler.post {
                if (!isAdded) return@post
                isCopyingAttachments = false
                btnAddAttachment.alpha = 1f
                when (result) {
                    is AttachmentCopyResult.Success -> {
                        attachments.addAll(result.attachments)
                        renderAttachmentList(requireContext(), config)
                    }
                    AttachmentCopyResult.SizeLimitExceeded -> {
                        Toast.makeText(
                            requireContext(),
                            config.feedbackAttachmentTooLargeMessage,
                            Toast.LENGTH_LONG
                        ).show()
                    }
                    AttachmentCopyResult.ReadError -> {
                        Toast.makeText(
                            requireContext(),
                            config.feedbackAttachmentReadErrorMessage,
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
        }
    }

    private fun renderAttachmentList(context: Context, config: SmartRateConfig) {
        val maxCount = config.feedbackMaxAttachments.coerceAtLeast(0)
        tvFeedbackAttachmentCount.text = "${attachments.size}/$maxCount"

        layoutAttachmentList.removeAllViews()
        if (attachments.isEmpty()) {
            layoutAttachmentList.visibility = View.GONE
            return
        }

        layoutAttachmentList.visibility = View.VISIBLE
        val inflater = LayoutInflater.from(context)
        val rowRadiusPx = SmartRateUiUtils.dpToPx(context, 12f)
        val thumbRadiusPx = SmartRateUiUtils.dpToPx(context, 8f)
        val strokePx = SmartRateUiUtils.dpToPx(context, 1f).roundToInt().coerceAtLeast(1)

        attachments.forEachIndexed { index, attachment ->
            val rowView = inflater.inflate(R.layout.item_feedback_attachment, layoutAttachmentList, false)
            val lp = rowView.layoutParams as? ViewGroup.MarginLayoutParams
            if (lp != null && index == attachments.lastIndex) {
                lp.bottomMargin = 0
                rowView.layoutParams = lp
            }
            rowView.background = SmartRateUiUtils.createRoundedRectDrawable(
                fillColor = colors.inputBackgroundColor,
                cornerRadiusPx = rowRadiusPx,
                strokeWidthPx = strokePx,
                strokeColor = colors.inputBorderColor
            )

            val ivThumb = rowView.findViewById<ImageView>(R.id.ivAttachmentThumb)
            val tvName = rowView.findViewById<TextView>(R.id.tvAttachmentName)
            val tvSize = rowView.findViewById<TextView>(R.id.tvAttachmentSize)
            val btnRemove = rowView.findViewById<ImageButton>(R.id.btnRemoveAttachment)

            ivThumb.clipToOutline = true
            ivThumb.background = SmartRateUiUtils.createRoundedRectDrawable(
                fillColor = colors.chipSelectedBackgroundColor,
                cornerRadiusPx = thumbRadiusPx
            )
            val thumbBitmap = if (attachment.isImage) decodeSampledThumbnail(attachment.filePath) else null
            if (thumbBitmap != null) {
                ivThumb.clearColorFilter()
                ivThumb.setPadding(0, 0, 0, 0)
                ivThumb.scaleType = ImageView.ScaleType.CENTER_CROP
                ivThumb.setImageBitmap(thumbBitmap)
            } else {
                val iconPad = SmartRateUiUtils.dpToPx(context, 6f).roundToInt()
                ivThumb.setPadding(iconPad, iconPad, iconPad, iconPad)
                ivThumb.scaleType = ImageView.ScaleType.CENTER_INSIDE
                ivThumb.setImageResource(
                    if (attachment.isImage) R.drawable.srd_ic_image else R.drawable.srd_ic_file
                )
                ivThumb.setColorFilter(colors.chipSelectedTextColor)
            }

            tvName.text = attachment.displayName
            tvName.setTextColor(colors.titleColor)
            tvSize.text = Formatter.formatShortFileSize(context, attachment.sizeBytes)
            tvSize.setTextColor(colors.messageColor)

            btnRemove.setColorFilter(colors.messageColor)
            btnRemove.background = SmartRateUiUtils.createRoundedButtonDrawable(
                fillColor = Color.TRANSPARENT,
                rippleBaseColor = colors.titleColor,
                cornerRadiusPx = SmartRateUiUtils.dpToPx(context, 16f)
            )
            btnRemove.setOnClickListener {
                val removed = attachments.removeAt(index)
                FeedbackAttachmentHelper.deleteAttachmentFile(removed)
                renderAttachmentList(context, config)
            }

            layoutAttachmentList.addView(rowView)
        }
    }

    private fun decodeSampledThumbnail(filePath: String): Bitmap? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(filePath, bounds)
            val targetSize = 96
            var sampleSize = 1
            while (bounds.outWidth / sampleSize > targetSize * 2 && bounds.outHeight / sampleSize > targetSize * 2) {
                sampleSize *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            BitmapFactory.decodeFile(filePath, opts)
        } catch (_: Exception) {
            null
        }
    }

    private fun submitFeedbackForm(
        context: Context,
        config: SmartRateConfig,
        tracker: SmartRateTracker,
        recordDismissals: Boolean
    ) {
        val message = etFeedbackMessage.text?.toString()?.trim().orEmpty()
        if (message.isEmpty()) {
            tvFeedbackMessageError.visibility = View.VISIBLE
            updateMessageBoxStroke(focused = true, hasError = true)
            etFeedbackMessage.requestFocus()
            return
        }

        val selectedCategory = config.feedbackCategories.firstOrNull { it.id == selectedCategoryId }
        val finalSubject = SmartRateEmailHelper.formatStructuredSubject(
            baseSubject = config.feedbackSubject,
            category = selectedCategory
        )
        val finalBody = SmartRateEmailHelper.formatStructuredBody(
            context = context,
            appName = config.appName,
            categoryLabel = config.feedbackCategoryLabel,
            selectedCategory = selectedCategory,
            message = message,
            includeDeviceInfo = includeDeviceInfo
        )
        val uris = attachments.map { it.contentUri }

        actionHandled = true
        if (recordDismissals) {
            tracker.recordDismissal()
        }
        config.onFeedbackClicked?.invoke()
        config.onFeedbackSubmitted?.invoke(
            FeedbackSubmission(
                category = selectedCategory,
                message = message,
                attachmentCount = uris.size,
                includeDeviceInfo = includeDeviceInfo
            )
        )

        dismissAllowingStateLoss()

        SmartRateEmailHelper.sendEmail(
            context = context,
            email = config.supportEmail,
            appName = config.appName,
            subject = finalSubject,
            body = finalBody,
            chooserTitle = config.emailChooserTitle,
            emailCopiedMessage = config.emailCopiedMessage,
            attachmentUris = uris,
            prioritizeGmail = config.prioritizeGmail
        )
    }

    private fun switchToStep(step: Step) {
        if (currentStep == step) return
        currentStep = step
        applyStepVisibility(animated = true)
    }

    private fun applyStepVisibility(animated: Boolean) {
        if (animated) {
            val transition = AutoTransition().apply { duration = 200L }
            TransitionManager.beginDelayedTransition(rootLayout, transition)
        }
        if (currentStep == Step.RATE) {
            layoutRateStep.visibility = View.VISIBLE
            layoutFeedbackStep.visibility = View.GONE
        } else {
            layoutRateStep.visibility = View.GONE
            layoutFeedbackStep.visibility = View.VISIBLE
        }
    }

    private fun restoreAttachments(savedInstanceState: Bundle) {
        val paths = savedInstanceState.getStringArrayList(KEY_ATTACHMENT_PATHS) ?: return
        val uris = savedInstanceState.getStringArrayList(KEY_ATTACHMENT_URIS) ?: return
        val names = savedInstanceState.getStringArrayList(KEY_ATTACHMENT_NAMES) ?: return
        val mimes = savedInstanceState.getStringArrayList(KEY_ATTACHMENT_MIMES) ?: return
        val sizes = savedInstanceState.getLongArray(KEY_ATTACHMENT_SIZES) ?: return

        val count = minOf(paths.size, uris.size, names.size, mimes.size, sizes.size)
        attachments.clear()
        for (i in 0 until count) {
            attachments.add(
                CachedAttachment(
                    filePath = paths[i],
                    contentUri = uris[i].toUri(),
                    displayName = names[i],
                    mimeType = mimes[i],
                    sizeBytes = sizes[i]
                )
            )
        }
    }

    companion object {
        internal const val TAG = "SmartRateBottomSheetDialog"
        private const val ARG_SESSION_ID = "srd_session_id"
        private const val MAX_SHEET_WIDTH_DP = 520f

        private const val KEY_STEP = "srd_step"
        private const val KEY_SELECTED_CATEGORY_ID = "srd_selected_category"
        private const val KEY_INCLUDE_DEVICE_INFO = "srd_include_device_info"
        private const val KEY_ATTACHMENT_PATHS = "srd_att_paths"
        private const val KEY_ATTACHMENT_URIS = "srd_att_uris"
        private const val KEY_ATTACHMENT_NAMES = "srd_att_names"
        private const val KEY_ATTACHMENT_MIMES = "srd_att_mimes"
        private const val KEY_ATTACHMENT_SIZES = "srd_att_sizes"

        internal fun newInstance(sessionId: String): SmartRateBottomSheetDialogFragment {
            return SmartRateBottomSheetDialogFragment().apply {
                arguments = Bundle().apply {
                    putString(ARG_SESSION_ID, sessionId)
                }
            }
        }
    }
}
