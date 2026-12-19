# Production R8 / ProGuard rules for Maisha: life simulator

# Preserve crisp Play Console crash stack traces
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# kotlinx.serialization
-keepattributes *Annotation*,InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.maisha.game.data.**$$serializer { *; }
-keepclassmembers class com.maisha.game.data.** {
    *** Companion;
}
-keepclasseswithmembers class com.maisha.game.data.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep @kotlinx.serialization.Serializable class com.maisha.game.** { *; }

# Room entities and database classes
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class com.maisha.game.data.local.** { *; }

# Google Play Billing v8 & In-App Review
-keep class com.android.billingclient.api.** { *; }
-dontwarn com.android.billingclient.api.**
-keep class com.google.android.play.core.review.** { *; }
-dontwarn com.google.android.play.core.**

# Google Play Games Services v2 & Unity Ads
-keep class com.google.android.gms.games.** { *; }
-dontwarn com.google.android.gms.**
-keep class com.unity3d.ads.** { *; }
-keep class com.unity3d.services.** { *; }
-keep public class gatewayprotocol.v1.** { *; }
-dontwarn com.unity3d.**

# OkHttp / Okio optional TLS provider suppressions
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
-dontwarn javax.annotation.**

# Coil / Compose / WorkManager / Hilt compatibility
-dontwarn org.codehaus.mojo.animal_sniffer.IgnoreJRERequirement
