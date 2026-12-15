# Keep @Keep annotated classes and members (OTA update DTOs, settings models, recording items)
-keepattributes Signature,InnerClasses,EnclosingMethod
-keepattributes *Annotation*
-keep @androidx.annotation.Keep class * { *; }
-keepclassmembers class * {
    @androidx.annotation.Keep <fields>;
    @androidx.annotation.Keep <methods>;
}

# Keep Kotlin Serialization / Reflection / Coroutines safely
-keepclassmembers class kotlinx.coroutines.** { *; }
-dontwarn okhttp3.**
-dontwarn okio.**
