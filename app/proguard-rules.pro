# Reglas ProGuard específicas del proyecto

# Retrofit / Gson - conservar modelos de datos usados en la deserialización
-keep class com.example.telegramadmin.data.remote.model.** { *; }
-keepattributes Signature
-keepattributes *Annotation*
-dontwarn okhttp3.**
-dontwarn retrofit2.**
-dontwarn org.codehaus.mojo.animal_sniffer.*

# Room
-keep class * extends androidx.room.RoomDatabase
-dontwarn androidx.room.paging.**
