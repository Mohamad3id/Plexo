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
