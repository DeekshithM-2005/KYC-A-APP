# Add project specific ProGuard rules here.
# By default, the flags in this file are appended to flags specified
# in the Android SDK tools proguard files.

# Keep BlockID models for serialization
-keepclassmembers class com.blockid.app.domain.model.** { *; }

# Ktor
-keep class io.ktor.** { *; }
-dontwarn io.ktor.**

# Kotlin Serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.blockid.app.**$$serializer { *; }
-keepclassmembers class com.blockid.app.** {
    *** Companion;
}
-keepclasseswithmembers class com.blockid.app.** {
    kotlinx.serialization.KSerializer serializer(...);
}
