# DevSpec ProGuard / R8 Rules
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# Keep hidden Android API reflection targets used safely for battery/properties
-dontwarn com.android.internal.os.PowerProfile
-dontwarn android.os.SystemProperties

# Keep data models if inspected via reflection
-keep class id.devspec.app.data.model.** { *; }
-keep class id.devspec.app.widget.DevSpecWidgetProvider { *; }
-keep class id.devspec.app.service.FloatingMonitorService { *; }
