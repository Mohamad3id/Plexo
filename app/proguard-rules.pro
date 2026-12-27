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

# Keep only reflective Media3 source factories instead of all Media3 classes
-keep class androidx.media3.exoplayer.hls.HlsMediaSource$Factory { <init>(...); }
-keep class androidx.media3.exoplayer.dash.DashMediaSource$Factory { <init>(...); }
-keep class androidx.media3.exoplayer.smoothstreaming.SsMediaSource$Factory { <init>(...); }
-keep class androidx.media3.exoplayer.rtsp.RtspMediaSource$Factory { <init>(...); }
-dontwarn androidx.media3.**

# Keep CameraX reflective providers & ZXing decoders without blocking shrinking
-keep class * implements androidx.camera.core.CameraXConfig$Provider { *; }
-keep class androidx.camera.camera2.Camera2Config$DefaultProvider { *; }
-dontwarn androidx.camera.**
-dontwarn com.google.zxing.**

# Keep OkHttp platform checks quiet while allowing shrinking
-dontwarn okhttp3.internal.platform.**
-dontwarn okio.**

# Keep app update/notification/model reflection-safe classes
-keep class com.example.update.** { *; }
-keep class com.example.notifications.** { *; }
-keep class com.example.model.** { *; }

# Keep launcher entry points, ViewModel, sync, Google TV, and screensaver components
-keep class com.example.PlexoApplication { *; }
-keep class com.example.MainActivity { *; }
-keep class com.example.viewmodel.PlexoViewModel { *; }
-keep class com.example.data.sync.** { *; }
-keep class com.example.tv.** { *; }
-keep class com.example.screensaver.** { *; }
