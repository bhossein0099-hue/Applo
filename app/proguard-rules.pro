# ProGuard / R8 rules for SiteToApp (Myket release builds)

# Preserve public Compose & ViewModel entry points
-keep class com.example.MainActivity { *; }
-keepclassmembers class * extends androidx.lifecycle.ViewModel {
    <init>(...);
}

# Preserve DataStore Preferences wire classes
-keepclassmembers class * extends androidx.datastore.preferences.protobuf.GeneratedMessageLite {
    <fields>;
}

# Keep our data model field names clean for debugging/stack traces
-keep class com.example.data.BuildHistoryItem { *; }
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
