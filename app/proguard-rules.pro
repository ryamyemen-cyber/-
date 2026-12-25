# Al-Adham Pharma (PharmaPath Universal) R8 / ProGuard Rules

-keepattributes SourceFile,LineNumberTable,*Annotation*,Signature,InnerClasses,EnclosingMethod
-renamesourcefileattribute SourceFile

# Preserve @Keep annotated classes and Firestore POJOs
-keep @androidx.annotation.Keep class * { *; }
-keepclassmembers class com.example.data.remote.** { *; }

# Preserve Room entities & TypeConverters
-keep class com.example.data.local.**Entity { *; }
-keep class * extends androidx.room.RoomDatabase

# Firebase & Firestore / App Check / AI Logic safety rules
-dontwarn com.google.firebase.ai.**
-dontwarn com.google.appengine.**
-dontwarn org.joda.time.**
-keepnames class com.google.firebase.firestore.** { *; }

# AndroidX Credential Manager & Google Identity
-keep class androidx.credentials.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }
