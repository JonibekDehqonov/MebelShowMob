# Свои правила R8 для релиза. Библиотеки (Ktor, kotlinx.serialization, Koin, Coil,
# Compose) приносят правила сами — сюда только то, чего им не хватает.

# Номера строк в отчётах о падениях из Play Console; имена восстанавливает mapping.txt.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
