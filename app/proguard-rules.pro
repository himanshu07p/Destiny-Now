# Keep kotlinx.serialization serializers
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.destiny.now.**$$serializer { *; }
-keepclassmembers class com.destiny.now.** {
    *** Companion;
}
-keepclasseswithmembers class com.destiny.now.** {
    kotlinx.serialization.KSerializer serializer(...);
}
