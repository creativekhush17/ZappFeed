# ZappFeed ProGuard / R8 Rules

# Preserve stack trace line numbers for crash debugging
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Preserve WebView @JavascriptInterface methods (ZappFeedBridge)
-keepattributes JavascriptInterface
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}

# Preserve Room entities, DAOs, and Database classes
-keep class com.example.data.local.** { *; }

# Preserve BroadcastReceivers declared in AndroidManifest.xml
-keep class com.example.notifications.** { *; }
