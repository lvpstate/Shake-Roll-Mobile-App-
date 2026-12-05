# Hardened R8 / ProGuard rules for Shake & Roll

# Hide internal source filenames in obfuscated release stack traces
-renamesourcefileattribute SourceFile

# Strip verbose debug/info logging in release builds
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int i(...);
    public static int d(...);
}

# Preserve DataStore Preferences protobuf classes during shrinking
-keep class androidx.datastore.preferences.protobuf.** { *; }
-dontwarn androidx.datastore.preferences.protobuf.**
