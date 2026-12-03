# Keep Firestore & domain data models for serialization
-keep class zm.konza.app.domain.model.** { *; }
-keep class zm.konza.app.data.remote.** { *; }

# Keep Firebase SDK annotations & metadata
-keepattributes Signature
-keepattributes *Annotation*
-keepattributes EnclosingMethod
-keepattributes InnerClasses

# Coroutines
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
