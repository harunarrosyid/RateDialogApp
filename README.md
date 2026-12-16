# Smart Rate Dialog

[![JitPack](https://jitpack.io/v/harunarrosyid/RateDialogApp.svg)](https://jitpack.io/#harunarrosyid/RateDialogApp)

`smartratedialog` is a lightweight, production-ready Android Bottom Sheet rating and support prompt library compatible with **Android Gradle Plugin 9.x (R8 Full Mode)**, **API 24–37 (Android 17)**, **Material Light/Dark Mode**, **multi-language & RTL layouts**, and **Google Play Ratings & Reviews policies**.

## Features

- **Google Play Policy Compliant:** Presents the Play Store rating button, support email button, and dismiss ("Later") button openly side-by-side—without review gating or sentiment filtering.
- **Google Play In-App Review + Direct Play Store Fallback:** Supports `ReviewManagerFactory` (`ReviewMode.IN_APP_REVIEW_WITH_FALLBACK`) and `ReviewMode.DIRECT_PLAY_STORE` for a guaranteed response even when Play Core quotas are reached.
- **Adaptive Light/Dark Mode & Custom Theming:** Automatically inherits your app's Material Light/Dark surface and text colors, with optional `SmartRateStyle` overrides (accent color, surface color, corner radius, automatic contrast calculation).
- **Multi-Language & RTL Ready:** Pass all UI strings from your host app's `strings.xml`. Buttons use `wrap_content` + `minHeight` + vertical padding so long translations (German, French, Russian, Arabic, etc.) never clip.
- **Built-in Frequency & Snooze Tracker:** `SmartRateTracker` / `SmartRate.showIfEligible(...)` manages `minActions`, `snoozeDays`, `maxDismissals`, and rated status via `SharedPreferences`.
- **Zero Glide / Zero Heavy Dependencies:** Supports local drawable icons (`iconRes`), lightweight built-in async URL loading (`DefaultPromoImageLoader`), or a custom `PromoImageLoader`.
- **Structured Feedback Form & File Attachments:** Built-in 2-step bottom sheet (or standalone `SmartRate.showFeedback(...)`) with selectable categories (Criticism, Suggestion, Review, Bug), multi-file attachment picker (`FileProvider` cached safely, up to 5 files / 20 MB), optional device diagnostics toggle, and **Gmail Compose direct launch** with fallback to installed email clients & clipboard.

---

## Installation

Step 1: Add the JitPack repository in `settings.gradle.kts`:

```kotlin
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        maven("https://jitpack.io")
    }
}
```

Step 2: Add the dependency in your module's `build.gradle.kts`:

```kotlin
dependencies {
    implementation("com.github.harunarrosyid:RateDialogApp:2.0.0")
}
```

---

## Quick Start

### 1. Automatic Frequency & Snooze Flow

```kotlin
// Call when the user completes a meaningful action (e.g. saved a note, exported an image)
SmartRate.incrementActionCount(this)

// Shows the dialog only when actionCount >= 2, not snoozed for 3 days,
// dismissed fewer than 3 times, and not already rated
SmartRate.showIfEligible(
    context = this,
    config = SmartRateConfig(
        appName = getString(R.string.app_name),
        supportEmail = "support@example.com",
        packageName = packageName,
        titleText = getString(R.string.rate_title),
        messageText = getString(R.string.rate_message),
        btnRateText = getString(R.string.rate_now),
        btnLaterText = getString(R.string.rate_later),
        btnFeedbackText = getString(R.string.rate_feedback),
        promoHeaderText = getString(R.string.rate_promo_header),
        promoActionText = getString(R.string.rate_promo_action),
        reviewMode = ReviewMode.IN_APP_REVIEW_WITH_FALLBACK,
        minActions = 2,
        snoozeDays = 3,
        maxDismissals = 3
    )
)
```

### 2. Custom Theme Colors (e.g. Gold Accent) & Cross-Promotion

```kotlin
val style = SmartRateStyle(
    accentColor = Color.parseColor("#FFB300"), // Text contrast is auto-computed if onAccentColor is null
    sheetCornerRadiusDp = 24f,
    buttonCornerRadiusDp = 12f
)

val promoApps = listOf(
    PromoItem(
        title = "iNotes",
        description = "Fast offline notes and checklists",
        iconRes = R.drawable.ic_promo_inotes,
        actionUrl = "https://play.google.com/store/apps/details?id=com.example.inotes",
        actionText = getString(R.string.promo_install)
    )
)

SmartRate.show(
    context = this,
    config = SmartRateConfig(
        appName = getString(R.string.app_name),
        supportEmail = "support@example.com",
        packageName = packageName,
        reviewMode = ReviewMode.DIRECT_PLAY_STORE,
        promoApps = promoApps,
        style = style
    )
)
```

### 3. Structured Feedback Form with Attachments (Direct Launch)

Use `SmartRate.showFeedback(...)` from a Settings or Help screen (requires a `FragmentActivity` / `AppCompatActivity` for the built-in file picker). Clicking **Send Feedback** in `SmartRate.show(...)` also opens this form automatically unless `enableFeedbackForm = false`.

```kotlin
SmartRate.showFeedback(
    context = this,
    config = SmartRateConfig(
        appName = getString(R.string.app_name),
        supportEmail = "support@example.com",
        packageName = packageName,
        prioritizeGmail = true,
        feedbackCategories = listOf(
            FeedbackCategory(id = "criticism", label = "Criticism", subjectTag = "Criticism"),
            FeedbackCategory(id = "suggestion", label = "Suggestion", subjectTag = "Suggestion"),
            FeedbackCategory(id = "review", label = "Review", subjectTag = "Review"),
            FeedbackCategory(id = "bug", label = "Bug", subjectTag = "Bug")
        ),
        feedbackMaxAttachments = 5,
        onFeedbackSubmitted = { submission ->
            // Optional analytics / confirmation callback
        }
    )
)
```

### 4. Tracker Helpers

```kotlin
SmartRate.incrementActionCount(context)
val eligible = SmartRate.shouldShow(context, minActions = 2, snoozeDays = 3, maxDismissals = 3)
SmartRate.recordDismissal(context)
SmartRate.markRated(context)
SmartRate.reset(context)
```
