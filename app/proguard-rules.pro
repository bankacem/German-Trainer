# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# If your project uses WebView with JS, uncomment the following
# and specify the fully qualified class name to the JavaScript interface
# class:
#-keepclassmembers class fqcn.of.javascript.interface.for.webview {
#   public *;
#}

# Preserve line numbers for clean crash reports
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Keep R8 shrinking & resource shrinking enabled while skipping slow whole-program optimization passes (prevents publish 504 timeouts)
-dontoptimize

# Preserve Kotlin metadata and runtime annotations required by Room & Firebase
-keepattributes RuntimeVisibleAnnotations,RuntimeVisibleParameterAnnotations,Signature,InnerClasses,EnclosingMethod
-keep class kotlin.Metadata { *; }

# Firebase Firestore @Keep / @IgnoreExtraProperties models and remote repositories
-keep class com.example.data.remote.** { *; }
-keepclassmembers class com.example.data.remote.** { *; }

# Community and Chat models
-keep class com.example.community.** { *; }
-keepclassmembers class com.example.community.** { *; }

# Room Database, Entities, and DAOs
-keep class com.example.data.local.** { *; }
-keepclassmembers class com.example.data.local.** { *; }

# Vosk & JNA native bindings
-keep class org.vosk.** { *; }
-keepclassmembers class org.vosk.** { *; }
-keep class com.sun.jna.** { *; }
-keepclassmembers class com.sun.jna.** { *; }
-keep class * extends com.sun.jna.Structure { *; }
-keepclassmembers class * extends com.sun.jna.Structure { *; }
-keep class * extends com.sun.jna.PointerType { *; }
-keepclassmembers class * extends com.sun.jna.PointerType { *; }
-keep class * extends com.sun.jna.Callback { *; }
-keepclassmembers class * extends com.sun.jna.Callback { *; }
-keep class * extends com.sun.jna.NativeMapped { *; }
-keepclassmembers class * extends com.sun.jna.NativeMapped { *; }
-dontwarn com.sun.jna.**
-dontwarn org.vosk.**
-dontwarn java.awt.**

# OkHttp / Conscrypt optional platform warnings
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

