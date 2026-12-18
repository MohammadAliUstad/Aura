# Settings are stored as JSON through kotlinx.serialization.
-keepattributes *Annotation*, InnerClasses
-keep,includedescriptorclasses class com.aura.fx.**$$serializer { *; }
-keepclassmembers class com.aura.fx.** { *** Companion; }
-keepclasseswithmembers class com.aura.fx.** { kotlinx.serialization.KSerializer serializer(...); }
