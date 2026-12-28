# Uranus - règles R8
# GeckoView et AndroidX fournissent leurs propres règles.
-keepattributes SourceFile,LineNumberTable
-dontwarn org.yaml.snakeyaml.**
# Tor : la partie native accède aux champs Java par leur nom.
-keep class org.torproject.jni.** { *; }
-keep class net.freehaven.tor.control.** { *; }
