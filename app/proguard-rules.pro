# Keep Moshi generated adapters & annotated models
-keepclasseswithmembers class * {
    @com.squareup.moshi.JsonClass *;
}
-keep class **JsonAdapter { *; }
-keepclassmembers class * {
    @com.squareup.moshi.Json <fields>;
}

# Keep Retrofit service interfaces
-keepattributes Signature, RuntimeVisibleAnnotations, RuntimeVisibleParameterAnnotations
-keep,allowobfuscation,allowshrinking interface retrofit2.Call
-keep,allowobfuscation,allowshrinking class retrofit2.Response
-keep interface com.example.data.OpenMeteoApi { *; }
-keep interface com.example.data.OpenMeteoGeoApi { *; }

# Keep Room database & entities
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-keep class com.example.data.*Entity { *; }

# Keep AndroidManifest components
-keep public class com.example.standby.StandbyActivity
-keep public class com.example.standby.NoxDreamService
-keep public class com.example.system.ChargingReceiver
-keep public class com.example.system.ChargingMonitorService
-keep public class com.example.system.NoxNotificationListenerService
-keep public class com.example.system.StandbyTileService

# Avoid stripping source line numbers for diagnostics
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# OkHttp optional TLS providers (not used on Android)
-dontwarn org.bouncycastle.jsse.**
-dontwarn org.conscrypt.**
-dontwarn org.openjsse.**
