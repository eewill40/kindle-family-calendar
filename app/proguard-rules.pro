# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.kts.

# Keep Room entities
-keep class com.kindlecalendar.app.data.model.** { *; }

# Keep CalDAV classes
-keep class com.github.amitshekhariitbhu.calendardav.** { *; }

# Keep Gson
-keepattributes Signature
-keepattributes *Annotation*
-keep class com.google.gson.** { *; }
