# Preserve generic signatures, annotations, inner/enclosing class metadata, and stack trace info
# Required by Gson (TypeToken, @SerializedName) and Retrofit (suspend functions, DataWrapper<T>)
-keepattributes Signature
-keepattributes InnerClasses
-keepattributes EnclosingMethod
-keepattributes Exceptions
-keepattributes *Annotation*
-keepattributes RuntimeVisibleAnnotations, RuntimeVisibleParameterAnnotations, AnnotationDefault
-keepattributes SourceFile, LineNumberTable
-renamesourcefileattribute SourceFile

# Preserve @Keep annotated classes and members
-keep @androidx.annotation.Keep class * { *; }
-keepclassmembers class * {
    @androidx.annotation.Keep *;
}

# Gson: keep TypeToken and its subclasses so generic type arguments are preserved
-keep class com.google.gson.reflect.TypeToken { *; }
-keep class * extends com.google.gson.reflect.TypeToken { *; }
-keep class com.google.gson.stream.** { *; }
-keep class * extends com.google.gson.TypeAdapter
-keep class * implements com.google.gson.TypeAdapterFactory
-keep class * implements com.google.gson.JsonSerializer
-keep class * implements com.google.gson.JsonDeserializer

# Gson: preserve all fields annotated with @SerializedName
-keepclassmembers,allowobfuscation class * {
    @com.google.gson.annotations.SerializedName <fields>;
}

# Retrofit: preserve generic wrappers, suspend Continuation, and service interface metadata
-keep,allowobfuscation,allowshrinking interface retrofit2.Call
-keep,allowobfuscation,allowshrinking class retrofit2.Response
-keep,allowobfuscation,allowshrinking class kotlin.coroutines.Continuation
-keep,allowobfuscation,allowshrinking class retrofit2.http.** { *; }

-keepclassmembers,allowshrinking,allowobfuscation interface * {
    @retrofit2.http.* <methods>;
}

# Radiosali API models, Retrofit service interface, and remote DTOs
-keep class com.radiosali.app.domain.model.** { *; }
-keep class com.radiosali.app.data.remote.** { *; }

# Local JSON catalog model deserialized by Gson from assets/international_radios.json
-keep class com.radiosali.app.data.local.InternationalRadioStation { *; }
-keepclassmembers class com.radiosali.app.data.local.InternationalRadioStation {
    <fields>;
    <init>(...);
}

# Local Gson-serialized session, resume, cache, banner, and library backup models
-keep class com.radiosali.app.data.local.CatalogSnapshot { *; }
-keep class com.radiosali.app.data.local.SavedPlaybackSession { *; }
-keep class com.radiosali.app.data.local.ResumeEntry { *; }
-keep class com.radiosali.app.domain.util.RadiosaliLibraryBackup { *; }
-keep class com.radiosali.app.data.remote.CentralBannerManifest { *; }

# Cafe Bazaar Poolakey in-app billing & AIDL service interfaces
-keep class ir.cafebazaar.poolakey.** { *; }
-dontwarn ir.cafebazaar.poolakey.**
-keep class com.farsitel.bazaar.** { *; }
-dontwarn com.farsitel.bazaar.**

# Direct Credential Manager & Google ID Sign-In (no Firebase)
-keep class com.google.android.gms.common.** { *; }
-keep class com.google.android.gms.tasks.** { *; }
-dontwarn com.google.android.gms.**
-keep class androidx.credentials.** { *; }
-dontwarn androidx.credentials.**
-keep class com.google.android.libraries.identity.googleid.** { *; }
-dontwarn com.google.android.libraries.identity.googleid.**

# Media3 playback service & Android Auto library browser
-keep class com.radiosali.app.playback.RadiosaliMediaService { *; }
-keep class com.radiosali.app.playback.AndroidAutoLibrary { *; }
-keep class androidx.media3.session.** { *; }
-dontwarn androidx.media3.**

# Ignore benign warnings from transitive dependencies
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn retrofit2.**
-dontwarn org.codehaus.mojo.animal_sniffer.IgnoreJRERequirement
