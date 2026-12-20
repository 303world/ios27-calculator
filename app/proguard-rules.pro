# Glasmio uses JNI for its liquid menu SDF and reflection-free Compose code, but keep it intact.
-keep class io.github.neoruaa.glasmio.** { *; }
-keepclasseswithmembernames class * {
    native <methods>;
}

# ML Kit digital ink loads model implementations through Play Services.
-keep class com.google.mlkit.** { *; }
-keep class com.google.android.gms.internal.mlkit_vision_digital_ink.** { *; }

# kotlinx.serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-keepclassmembers class io.github.world303.ios27calculator.** {
    *** Companion;
}
-keepclasseswithmembers class io.github.world303.ios27calculator.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# WorkManager / Room come in through ML Kit; keep their reflective pieces.
-keep class androidx.work.** { *; }
-keep class androidx.room.** { *; }
-keep class * extends androidx.room.RoomDatabase { *; }
-keep class * extends androidx.work.ListenableWorker { *; }
-keep class androidx.sqlite.** { *; }
-dontwarn androidx.room.**

# R8 must not merge java.util.Random subclasses/hierarchy (ML Kit uses a custom Random).
-keep class java.util.Random { *; }
-keep class * extends java.util.Random { *; }
-keep class kotlin.random.** { *; }
-keep class * extends kotlin.random.Random { *; }
-keep class com.google.android.gms.internal.mlkit_vision_digital_ink.** { *; }
-keep class com.google.mlkit.common.** { *; }
