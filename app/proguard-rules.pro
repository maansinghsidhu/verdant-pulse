# R8 / ProGuard keep rules for VerdantPulse (io.appfactory.verdantpulse)
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod
-dontwarn kotlin.annotations.jvm.**

# kotlinx.serialization
-keepattributes RuntimeVisibleAnnotations,AnnotationDefault
-dontwarn kotlinx.serialization.**
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class io.appfactory.verdantpulse.**.**$$serializer { *; }
-keepclassmembers class io.appfactory.verdantpulse.**.** {
    *** Companion;
}
-keepclasseswithmembers class io.appfactory.verdantpulse.**.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-if @kotlinx.serialization.Serializable class **
-keepclassmembers class <1> {
    static <1>$Companion Companion;
}
-keep @kotlinx.serialization.Serializable class io.appfactory.verdantpulse.domain.model.** { *; }

# Room database, entities, DAOs, and TypeConverters
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao class * { *; }
-keep class io.appfactory.verdantpulse.data.local.PlantEnumConverters { *; }
-keep class io.appfactory.verdantpulse.data.local.ConservatoryEnumConverters { *; }

# Jetpack Glance AppWidget, ActionCallbacks & Quick Settings Tile
-keep class * extends androidx.glance.appwidget.GlanceAppWidget { <init>(); }
-keep class * extends androidx.glance.appwidget.GlanceAppWidgetReceiver { *; }
-keep class * implements androidx.glance.appwidget.action.ActionCallback { <init>(); }
-keep class io.appfactory.verdantpulse.platform.tile.QuickLuxTileService { *; }

# Coroutines
-dontwarn kotlinx.coroutines.debug.**

# Firebase / Play Billing / Guava R8 guards
-dontwarn com.google.firebase.**
-dontwarn com.google.android.gms.**
-dontwarn com.android.billingclient.**
-dontwarn com.google.errorprone.annotations.**
-dontwarn javax.annotation.**
-dontwarn org.codehaus.mojo.animal_sniffer.**
-dontwarn javax.lang.model.**
-dontwarn com.google.auto.value.**
-dontwarn autovalue.shaded.**
