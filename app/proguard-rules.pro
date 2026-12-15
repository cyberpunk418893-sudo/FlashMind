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

# Keep @Keep annotated Firestore models and serialization constructors
-keep @androidx.annotation.Keep class * {
    <fields>;
    <methods>;
}
-keepclassmembers class com.example.model.** {
    <fields>;
    <init>(...);
}
-keepclassmembers class com.example.data.local.** {
    *;
}
-keepattributes Signature,InnerClasses,EnclosingMethod,SourceFile,LineNumberTable
-dontwarn com.google.firebase.**
-dontwarn com.google.android.gms.**
