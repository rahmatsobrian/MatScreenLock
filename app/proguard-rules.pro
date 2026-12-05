# Components declared in AndroidManifest.xml (Activity, AccessibilityService,
# BroadcastReceiver) are kept automatically by the AAPT2-generated rules.
# Strip verbose logging in release builds.
-assumenosideeffects class android.util.Log {
    public static *** d(...);
    public static *** v(...);
}
