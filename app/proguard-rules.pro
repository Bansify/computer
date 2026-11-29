# R8 / ProGuard rules for Bansify Computer
# Keeps Room, DataStore, Android components, and Coil/OkHttp reflection targets intact
# while letting R8 strip unused Material Icons Extended and unused library classes.

-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Android entry points declared in AndroidManifest.xml
-keep class com.bansify.computer.BansifyApplication { *; }
-keep class com.bansify.computer.MainActivity { *; }
-keep class com.bansify.computer.service.BansifyAccessibilityService { *; }

# Room database & generated implementations
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }
-keep class com.bansify.computer.data.local.** { *; }
-dontwarn androidx.room.paging.**

# Coroutines & Kotlin metadata safety
-keepclassmembers class kotlinx.coroutines.** {
    volatile <fields>;
}
-dontwarn kotlinx.coroutines.debug.**

# OkHttp / Okio / Conscrypt optional platform adapters used by Coil & OkHttp
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**
-dontwarn org.conscrypt.**
-dontwarn org.openjsse.**
-dontwarn org.bouncycastle.**
