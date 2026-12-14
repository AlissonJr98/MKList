# Regras R8/ProGuard do MKlist
# Room, Hilt, OkHttp e Kotlinx Serialization fornecem consumer rules proprias,
# mas mantemos salvaguardas explicitas para builds release com minify + shrinkResources.

# Preserva anotacoes necessarias para Kotlinx Serialization e Hilt
-keepattributes *Annotation*, InnerClasses, Signature, EnclosingMethod
-dontnote kotlinx.serialization.AnnotationsKt

# Mantem DTOs de backup JSON e rotas tipadas do Navigation Compose
-keep @kotlinx.serialization.Serializable class io.github.alissonjr98.mklist.** { *; }
-keepclassmembers class io.github.alissonjr98.mklist.** {
    *** Companion;
}
-keepclasseswithmembers class io.github.alissonjr98.mklist.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Mantem entidades e DAOs do Room e construtores dos Workers injetados pelo Hilt
-keep class io.github.alissonjr98.mklist.data.local.db.** { *; }
-keep class * extends androidx.work.CoroutineWorker {
    public <init>(...);
}

# Salvaguardas para OkHttp
-dontwarn okhttp3.**
-dontwarn okio.**

# ML Kit Barcode Scanning + Firebase Components + Barhopper JNI (R8 Full Mode)
# O firebase-components 16.1.0 nao declara <init>() na regra consumer, fazendo o R8 full mode
# remover o construtor de BarcodeRegistrar/CommonComponentRegistrar/VisionCommonRegistrar.
-keep class * implements com.google.firebase.components.ComponentRegistrar {
    public <init>();
    public java.util.List getComponents();
}
-keep class com.google.mlkit.** { *; }
-keep class com.google.android.libraries.barhopper.** { *; }
-keep class com.google.photos.vision.barhopper.** { *; }
-keep class com.google.barhopper.** { *; }
-keep class com.google.android.gms.dynamite.descriptors.com.google.mlkit.** { *; }
-keep class androidx.camera.camera2.Camera2Config$DefaultProvider { *; }
-dontwarn com.google.mlkit.**
-dontwarn com.google.android.libraries.barhopper.**

# Firebase Auth + Cloud Firestore + Credential Manager (Google Sign-In)
-keep class com.google.firebase.auth.** { *; }
-keep class com.google.firebase.firestore.** { *; }
-keep class androidx.credentials.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }
-dontwarn com.google.firebase.**
-dontwarn io.grpc.**

# Remove logs de debug no build release
-assumenosideeffects class android.util.Log {
    public static int d(...);
    public static int v(...);
    public static int i(...);
}
