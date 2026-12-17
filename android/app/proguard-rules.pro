# Room & local entities
-keep class * extends androidx.room.RoomDatabase
-keep class re.alon.sorties.data.local.** { *; }
-dontwarn androidx.room.paging.**

# Alon domain models & Firestore payloads
-keepclassmembers class re.alon.sorties.data.remote.dto.** { *; }
-keepclassmembers class re.alon.sorties.domain.model.** { *; }

# Firebase Firestore, App Check & Play Integrity
-keepattributes Signature,InnerClasses,EnclosingMethod
-keepclassmembers class * {
    @com.google.firebase.firestore.PropertyName <fields>;
    @com.google.firebase.firestore.PropertyName <methods>;
}
-dontwarn com.google.firebase.appcheck.**
-dontwarn com.google.android.play.core.**

# OpenStreetMap (osmdroid)
-keep class org.osmdroid.** { *; }
-dontwarn org.osmdroid.**

# Kotlin Coroutines
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-dontwarn kotlinx.coroutines.**
