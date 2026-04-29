# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.kts.

# Keep Room entities
-keep class com.klusar.llamadasno.data.database.** { *; }

# Keep data classes
-keepclassmembers class com.klusar.llamadasno.data.database.WorkRecordEntity { *; }

# Coroutines
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}

# DataStore
-keep class androidx.datastore.core.** { *; }
-keep class androidx.datastore.preferences.** { *; }
