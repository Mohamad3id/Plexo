# Plexo R8 / ProGuard optimization rules

-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
-dontwarn java.lang.invoke.**
-dontwarn javax.annotation.**

# Preserve LibVLC JNI classes & native callbacks
-keep class org.videolan.libvlc.** { *; }
-dontwarn org.videolan.libvlc.**

# Preserve Kotlinx Serialization & sync/network DTOs
-keepattributes *Annotation*,InnerClasses,Signature,EnclosingMethod
-keepclassmembers class * {
    *** Companion;
}
-keepclassmembers class * extends kotlinx.serialization.internal.GeneratedSerializer {
    *;
}
-keep @kotlinx.serialization.Serializable class com.example.** { *; }

# Keep Room entities & generated database implementations
-keep class * extends androidx.room.RoomDatabase
-keep class com.example.data.local.** { *; }

# Keep Media3 reflective HLS/DASH/SmoothStreaming factories & CameraX/ZXing
-keep class androidx.media3.** { *; }
-dontwarn androidx.media3.**
-keep class androidx.camera.** { *; }
-keep class com.google.zxing.** { *; }
-keep class com.example.update.** { *; }
-keep class com.example.notifications.** { *; }
-keep class okhttp3.** { *; }
-keep class okio.** { *; }
-keep class org.json.** { *; }
-keep class com.example.model.** { *; }
-keep class com.example.player.** { *; }
-keep class com.example.data.network.** { *; }

