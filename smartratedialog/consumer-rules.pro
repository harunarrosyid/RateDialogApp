# Consumer ProGuard / R8 Full Mode rules for smartratedialog
# Automatically merged by AGP 8.x / 9.x into host applications.

# Preserve @Keep annotations and annotated members in library and consumers
-keepattributes *Annotation*

# Keep public library entry points and data/enum models used across app boundaries
-keep class com.harunarrosyid.smartratedialog.SmartRate { *; }
-keep class com.harunarrosyid.smartratedialog.SmartRateConfig { *; }
-keep class com.harunarrosyid.smartratedialog.SmartRateConfig$Builder { *; }
-keep class com.harunarrosyid.smartratedialog.SmartRateStyle { *; }
-keep class com.harunarrosyid.smartratedialog.SmartRateStyle$Builder { *; }
-keep class com.harunarrosyid.smartratedialog.FeedbackCategory { *; }
-keep class com.harunarrosyid.smartratedialog.FeedbackSubmission { *; }
-keep class com.harunarrosyid.smartratedialog.SmartRateBottomSheetDialogFragment { *; }
-keep class com.harunarrosyid.smartratedialog.SmartRateFileProvider { *; }
-keep class com.harunarrosyid.smartratedialog.SmartRateTracker { *; }
-keep class com.harunarrosyid.smartratedialog.KeyValueStore { *; }
-keep class com.harunarrosyid.smartratedialog.SharedPreferencesStore { *; }
-keep class com.harunarrosyid.smartratedialog.PromoItem { *; }
-keep class com.harunarrosyid.smartratedialog.PromoImageLoader { *; }
-keep class com.harunarrosyid.smartratedialog.DefaultPromoImageLoader { *; }
-keepclassmembers enum com.harunarrosyid.smartratedialog.ReviewMode {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Google Play In-App Review (ReviewManagerFactory / ReviewInfo / AIDL internals) under R8 Full Mode
-keep class com.google.android.play.core.common.PlayCoreDialogWrapperActivity { *; }
-keep class com.google.android.play.core.review.** { *; }
-keep class * implements android.os.Parcelable {
    public static final android.os.Parcelable$Creator *;
}
-keepclassmembers class com.google.android.play.core.review.internal.** { *; }
-dontwarn com.google.android.play.core.**
