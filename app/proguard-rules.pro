# Regras R8/ProGuard do MKlist
# Room, Hilt, OkHttp e Kotlinx Serialization ja fornecem consumer rules proprias,
# mas mantemos salvaguardas explicitas para evitar problemas no build release.

# Mantem classes anotadas com @Serializable (rotas tipadas e backup JSON)
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt

# Mantem construtores dos Workers injetados pelo Hilt
-keep class * extends androidx.work.CoroutineWorker {
    public <init>(...);
}

# Remove logs de debug no build release
-assumenosideeffects class android.util.Log {
    public static int d(...);
    public static int v(...);
}
