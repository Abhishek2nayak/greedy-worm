-dontwarn kotlin.**

# Godot: the engine finds the Java side (and our plugin's @UsedByGodot methods) by name through JNI, so R8 must not
# rename or strip any of it.
-keep class org.godotengine.** { *; }
-keepclassmembers class * {
    @org.godotengine.godot.plugin.UsedByGodot <methods>;
}
-keep class * extends org.godotengine.godot.plugin.GodotPlugin { *; }
-dontwarn org.godotengine.**
