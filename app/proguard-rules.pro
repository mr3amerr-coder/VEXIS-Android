# VEXIS Release Optimization Rules
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Preserve game model enums and data classes if reflected
-keep class com.vexis.game.engine.** { *; }
