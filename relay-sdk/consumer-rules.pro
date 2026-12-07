# Consumer ProGuard rules for relay-sdk
-keep class org.relay.mesh.sdk.** { *; }
-keepclassmembers class * {
    @androidx.room.* <methods>;
}
