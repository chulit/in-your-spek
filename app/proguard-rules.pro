# YourSpec ProGuard / R8 Rules
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# Keep hidden Android API reflection targets used safely for battery/properties
-dontwarn com.android.internal.os.PowerProfile
-dontwarn android.os.SystemProperties

# Keep data models if inspected via reflection
-keep class id.yourspec.app.data.model.** { *; }
-keep class id.yourspec.app.widget.** { *; }
-keep class id.yourspec.app.service.FloatingMonitorService { *; }
