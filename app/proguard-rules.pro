# Retrofit 2.9 reads the generic types of suspend functions, and R8 would remove them. Without these
# rules a release build starts but loads nothing. Retrofit 2.10 and later bring them along.
-keep,allowobfuscation,allowshrinking class kotlin.coroutines.Continuation
-keep,allowobfuscation,allowshrinking class retrofit2.Response

# Readable line numbers in crash reports, together with the mapping file of the build.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
