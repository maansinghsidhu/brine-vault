# BrineVault ProGuard / R8 Full-Mode Keep Rules

# Kotlinx Serialization
-keepattributes *Annotation*,InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.northfield.brinevault.**$$serializer { *; }
-keepclassmembers class com.northfield.brinevault.** {
    *** Companion;
}
-keepclasseswithmembers class com.northfield.brinevault.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Room Database Entities & DAOs
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-dontwarn androidx.room.paging.**

# Google Play Billing Library v8
-keep class com.android.billingclient.api.** { *; }
-dontwarn com.android.billingclient.api.**

# Firebase AI Logic, Auth & Firestore
-keepattributes Signature
-keepattributes Exceptions
-keep class com.google.firebase.ai.** { *; }
-keep class com.google.firebase.auth.** { *; }
-keep class com.google.firebase.firestore.** { *; }

# Jetpack Glance Widgets & WorkManager
-keep class * extends androidx.glance.appwidget.GlanceAppWidgetReceiver
-keep class * extends androidx.glance.appwidget.action.ActionCallback
-keep class * extends androidx.work.CoroutineWorker
-keep class com.northfield.brinevault.notifications.** { *; }
