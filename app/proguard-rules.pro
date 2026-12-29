# Preserve source file and line numbers for readable crash stack traces.
-keepattributes SourceFile,LineNumberTable

# OSMDroid
-dontwarn org.osmdroid.**

# Note: Jetpack Compose, Room, Coil, Kotlin Coroutines, and Google Play Services
# bundle their own consumer ProGuard/R8 rules automatically.
