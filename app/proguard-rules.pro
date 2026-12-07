# Keep Room entities and DAOs
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-dontwarn androidx.room.paging.**

# Keep Bouncy Castle provider
-keep class org.bouncycastle.** { *; }
-dontwarn org.bouncycastle.**

# Keep Google Play Services Nearby
-keep class com.google.android.gms.nearby.** { *; }
