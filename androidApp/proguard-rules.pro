# NovaCart release shrinking rules.
# Keep line numbers so crash reports stay readable, but hide original file names.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# kotlinx.serialization: keep generated serializers and companion lookups.
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keepclasseswithmembers class kotlinx.serialization.json.** { kotlinx.serialization.KSerializer serializer(...); }
-keep,includedescriptorclasses class com.dev.novacart.**$$serializer { *; }
-keepclassmembers class com.dev.novacart.** {
    *** Companion;
}
-keepclasseswithmembers class com.dev.novacart.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Type-safe navigation routes and persisted JSON models are resolved by serializer at runtime.
-keep class com.dev.novacart.navigation.** { *; }
-keep class com.dev.novacart.domain.model.** { *; }

# Ktor and its optional logging backends.
-dontwarn io.ktor.**
-dontwarn org.slf4j.**
-dontwarn java.lang.management.**

# Coroutines debug agent is not shipped.
-dontwarn kotlinx.coroutines.debug.**
