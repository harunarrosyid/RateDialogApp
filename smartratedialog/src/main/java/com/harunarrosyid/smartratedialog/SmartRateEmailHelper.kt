package com.harunarrosyid.smartratedialog

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.core.content.pm.PackageInfoCompat
import androidx.core.net.toUri

internal object SmartRateEmailHelper {

    internal const val GMAIL_PACKAGE = "com.google.android.gm"

    fun sendEmail(
        context: Context,
        email: String,
        appName: String,
        subject: String,
        body: String,
        chooserTitle: String,
        emailCopiedMessage: String?,
        attachmentUris: List<Uri> = emptyList(),
        prioritizeGmail: Boolean = true
    ) {
        val trimmedEmail = email.trim()
        if (trimmedEmail.isEmpty()) return

        if (attachmentUris.isEmpty()) {
            sendWithoutAttachments(
                context = context,
                email = trimmedEmail,
                subject = subject,
                body = body,
                chooserTitle = chooserTitle,
                emailCopiedMessage = emailCopiedMessage,
                prioritizeGmail = prioritizeGmail
            )
        } else {
            sendWithAttachments(
                context = context,
                email = trimmedEmail,
                subject = subject,
                body = body,
                chooserTitle = chooserTitle,
                emailCopiedMessage = emailCopiedMessage,
                attachmentUris = attachmentUris,
                prioritizeGmail = prioritizeGmail
            )
        }
    }

    fun formatStructuredSubject(
        baseSubject: String,
        category: FeedbackCategory?
    ): String {
        val tag = category?.subjectTag?.trim().orEmpty()
        return if (tag.isNotEmpty()) "[$tag] $baseSubject" else baseSubject
    }

    fun formatStructuredBody(
        context: Context,
        appName: String,
        categoryLabel: String,
        selectedCategory: FeedbackCategory?,
        message: String,
        includeDeviceInfo: Boolean
    ): String {
        val trimmedMessage = message.trim()
        return buildString {
            if (selectedCategory != null) {
                append(categoryLabel).append(": ").append(selectedCategory.label).append("\n\n")
            }
            append(trimmedMessage)
            if (includeDeviceInfo) {
                append("\n\n")
                append(buildDeviceInfoBlock(context, appName))
            }
        }
    }

    fun buildLegacyFeedbackBody(
        context: Context,
        appName: String,
        bodyPrefix: String,
        includeDeviceInfo: Boolean
    ): String {
        if (!includeDeviceInfo) return bodyPrefix
        return buildString {
            append(bodyPrefix)
            if (!bodyPrefix.endsWith("\n")) append('\n')
            append('\n')
            append(buildDeviceInfoBlock(context, appName))
        }
    }

    private fun buildDeviceInfoBlock(context: Context, appName: String): String {
        val versionLabel = resolveAppVersionLabel(context)
        val deviceLabel = listOf(Build.MANUFACTURER, Build.MODEL)
            .filter { it.isNotBlank() }
            .distinct()
            .joinToString(" ")

        return buildString {
            append("---\n")
            append("App: ").append(appName)
            if (versionLabel.isNotEmpty()) {
                append(" (").append(versionLabel).append(')')
            }
            append('\n')
            if (deviceLabel.isNotEmpty()) {
                append("Device: ").append(deviceLabel).append('\n')
            }
            append("Android: ").append(Build.VERSION.RELEASE)
                .append(" (API ").append(Build.VERSION.SDK_INT).append(')')
        }
    }

    private fun sendWithoutAttachments(
        context: Context,
        email: String,
        subject: String,
        body: String,
        chooserTitle: String,
        emailCopiedMessage: String?,
        prioritizeGmail: Boolean
    ) {
        val baseIntent = Intent(Intent.ACTION_SENDTO).apply {
            data = "mailto:".toUri()
            putExtra(Intent.EXTRA_EMAIL, arrayOf(email))
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, body)
        }

        if (prioritizeGmail) {
            val gmailIntent = Intent(baseIntent).setPackage(GMAIL_PACKAGE)
            if (tryStartActivity(context, gmailIntent)) {
                return
            }
        }

        if (canResolve(context, baseIntent)) {
            val chooser = Intent.createChooser(baseIntent, chooserTitle)
            if (tryStartActivity(context, chooser)) {
                return
            }
        }

        copyEmailToClipboard(context, email, emailCopiedMessage)
    }

    private fun sendWithAttachments(
        context: Context,
        email: String,
        subject: String,
        body: String,
        chooserTitle: String,
        emailCopiedMessage: String?,
        attachmentUris: List<Uri>,
        prioritizeGmail: Boolean
    ) {
        val action = if (attachmentUris.size == 1) {
            Intent.ACTION_SEND
        } else {
            Intent.ACTION_SEND_MULTIPLE
        }
        val mimeType = resolveSharedMimeType(context, attachmentUris)
        val sharedClipData = buildAttachmentClipData(attachmentUris)

        val baseSendIntent = Intent(action).apply {
            type = mimeType
            putExtra(Intent.EXTRA_EMAIL, arrayOf(email))
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, body)
            if (attachmentUris.size == 1) {
                putExtra(Intent.EXTRA_STREAM, attachmentUris.first())
            } else {
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(attachmentUris))
            }
            clipData = sharedClipData
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        if (prioritizeGmail) {
            val gmailIntent = buildGmailComposeIntent(context, baseSendIntent)
            if (gmailIntent != null) {
                grantUriPermissions(context, GMAIL_PACKAGE, attachmentUris)
                if (tryStartActivity(context, gmailIntent)) {
                    return
                }
            }
        }

        // Fall back to installed email clients first so non-email share apps stay out when possible.
        val emailAppIntents = buildEmailAppIntents(context, baseSendIntent, attachmentUris)
        if (emailAppIntents.isNotEmpty()) {
            val chooser = Intent.createChooser(emailAppIntents.first(), chooserTitle).apply {
                if (emailAppIntents.size > 1) {
                    putExtra(
                        Intent.EXTRA_INITIAL_INTENTS,
                        emailAppIntents.drop(1).toTypedArray()
                    )
                }
                clipData = sharedClipData
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            if (tryStartActivity(context, chooser)) {
                return
            }
        }

        // Generic chooser fallback (e.g. if no mailto handler reported SEND capability).
        if (canResolve(context, baseSendIntent)) {
            val chooser = Intent.createChooser(baseSendIntent, chooserTitle).apply {
                clipData = sharedClipData
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            if (tryStartActivity(context, chooser)) {
                return
            }
        }

        copyEmailToClipboard(context, email, emailCopiedMessage)
    }

    private fun buildGmailComposeIntent(context: Context, baseSendIntent: Intent): Intent? {
        val packageIntent = Intent(baseSendIntent).setPackage(GMAIL_PACKAGE)
        val activities = queryActivities(context, packageIntent)
        if (activities.isEmpty()) return null

        val composeInfo = activities.firstOrNull { info ->
            val name = info.activityInfo?.name.orEmpty()
            name.contains("Compose", ignoreCase = true)
        } ?: activities.firstOrNull { info ->
            val name = info.activityInfo?.name.orEmpty()
            !name.contains("dynamite", ignoreCase = true) && !name.contains("chat", ignoreCase = true)
        }

        val activityName = composeInfo?.activityInfo?.name
        return if (!activityName.isNullOrBlank()) {
            Intent(baseSendIntent).apply {
                setPackage(GMAIL_PACKAGE)
                component = ComponentName(GMAIL_PACKAGE, activityName)
            }
        } else {
            packageIntent
        }
    }

    private fun queryActivities(context: Context, intent: Intent) = try {
        val pm = context.packageManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, 0)
        }
    } catch (_: Exception) {
        emptyList()
    }

    private fun buildEmailAppIntents(
        context: Context,
        baseSendIntent: Intent,
        attachmentUris: List<Uri>
    ): List<Intent> {
        val mailtoIntent = Intent(Intent.ACTION_SENDTO, "mailto:".toUri())
        val emailApps = queryActivities(context, mailtoIntent)

        val packages = emailApps.mapNotNull { it.activityInfo?.packageName }.distinct()
        return packages.mapNotNull { pkg ->
            val candidate = Intent(baseSendIntent).setPackage(pkg)
            if (canResolve(context, candidate)) {
                grantUriPermissions(context, pkg, attachmentUris)
                candidate
            } else {
                null
            }
        }
    }

    private fun resolveSharedMimeType(context: Context, uris: List<Uri>): String {
        val types = uris.mapNotNull { context.contentResolver.getType(it) }.distinct()
        return when {
            types.size == 1 -> types.first()
            types.isNotEmpty() && types.all { it.startsWith("image/") } -> "image/*"
            else -> "*/*"
        }
    }

    private fun buildAttachmentClipData(uris: List<Uri>): ClipData {
        val clip = ClipData.newRawUri("Attachments", uris.first())
        for (i in 1 until uris.size) {
            clip.addItem(ClipData.Item(uris[i]))
        }
        return clip
    }

    private fun grantUriPermissions(context: Context, targetPackage: String, uris: List<Uri>) {
        uris.forEach { uri ->
            try {
                context.grantUriPermission(
                    targetPackage,
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {
                // ClipData + FLAG_GRANT_READ_URI_PERMISSION handles transient grants.
            }
        }
    }

    private fun canResolve(context: Context, intent: Intent): Boolean {
        return try {
            intent.resolveActivity(context.packageManager) != null
        } catch (_: Exception) {
            false
        }
    }

    private fun tryStartActivity(context: Context, intent: Intent): Boolean {
        if (!canResolve(context, intent)) return false
        return try {
            if (context.findActivity() == null) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun resolveAppVersionLabel(context: Context): String {
        return try {
            val pm = context.packageManager
            val pkgInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(context.packageName, 0)
            }
            val versionName = pkgInfo.versionName.orEmpty()
            val versionCode = PackageInfoCompat.getLongVersionCode(pkgInfo)
            if (versionName.isNotEmpty()) "$versionName ($versionCode)" else versionCode.toString()
        } catch (_: Exception) {
            ""
        }
    }

    private fun copyEmailToClipboard(
        context: Context,
        email: String,
        customMessage: String?
    ) {
        try {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            clipboard?.setPrimaryClip(ClipData.newPlainText("Support Email", email))
        } catch (_: Exception) {
            // Ignore clipboard errors on restricted environments.
        }
        val toastText = customMessage ?: "No email app found. Support email copied: $email"
        Toast.makeText(context.applicationContext, toastText, Toast.LENGTH_LONG).show()
    }

    internal tailrec fun Context.findActivity(): Activity? = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext?.findActivity()
        else -> null
    }
}
