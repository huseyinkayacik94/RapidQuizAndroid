# R8 keep rules for the release build.
# kotlinx.serialization, Retrofit, OkHttp and AndroidX ship their own consumer rules; nothing extra is
# needed for the @Serializable DTOs or the Retrofit interface. Add rules here only for a real R8 problem.

# Readable crash stack traces in Play Console (the mapping file de-obfuscates names).
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
