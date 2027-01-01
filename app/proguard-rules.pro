# Settings are stored with kotlinx.serialization
-keepattributes *Annotation*, InnerClasses
-keep,includedescriptorclasses class com.dynamicisland.app.data.**$$serializer { *; }
-keepclassmembers class com.dynamicisland.app.data.** {
    *** Companion;
}
-keepclasseswithmembers class com.dynamicisland.app.data.** {
    kotlinx.serialization.KSerializer serializer(...);
}
