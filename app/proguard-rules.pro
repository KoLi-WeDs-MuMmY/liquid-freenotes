-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keep,includedescriptorclasses class com.liquidfreenotes.app.model.**$$serializer { *; }
-keepclassmembers class com.liquidfreenotes.app.model.** {
    *** Companion;
}
