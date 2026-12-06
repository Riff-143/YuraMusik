# OkHttp
-dontwarn okhttp3.**
-dontwarn okio.**

# App models are referenced via reflection-free JSON parsing, keep them for safety.
-keep class com.yuramusic.app.data.model.** { *; }

# Media3 session service entry point is referenced from the manifest.
-keep class com.yuramusic.app.playback.PlaybackService { *; }
