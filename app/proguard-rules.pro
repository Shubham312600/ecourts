# eCourts AI ProGuard / R8 Keep Rules

# Preserve Kotlin metadata & coroutines
-keepattributes RuntimeVisibleAnnotations,AnnotationDefault,Signature,InnerClasses,EnclosingMethod

# Preserve Firestore data models deserialized via reflection (toObject / toObjects)
-keep class com.example.data.** { *; }

# Preserve WebView JavaScript bridge methods annotated with @JavascriptInterface
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}
-keepclassmembers class com.example.network.ECourtsWebViewBridge$JsBridge {
    @android.webkit.JavascriptInterface <methods>;
}
-keepclassmembers class com.example.network.EVehicleLiveBridge$JsBridge {
    @android.webkit.JavascriptInterface <methods>;
}
-keepattributes *Annotation*

# Preserve Android AppWidget & Alarm receivers/services referenced from AndroidManifest.xml
-keep class com.example.alarm.** { *; }
-keep class com.example.widget.** { *; }
