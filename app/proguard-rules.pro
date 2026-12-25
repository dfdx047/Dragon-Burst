# Dragon Burst - regras R8/ProGuard para manter JNI, SDL3, WorkManager e reflexao seguros.

# Todos os metodos nativos e classes que os declaram
-keepclasseswithmembernames,includedescriptorclasses class * {
    native <methods>;
}

# SDL3 Java bridge chamado diretamente por libSDL3.so via JNI
-keep class org.libsdl.app.** { *; }

# Classes JNI do Dragon Burst chamadas por libgame.so / libmain.so
-keep class com.dfdx047.dragonburst.game.GameActivity { *; }
-keep class com.dfdx047.dragonburst.game.NativeGameState { *; }
-keep class com.dfdx047.dragonburst.data.GameLib { *; }
-keep class com.dfdx047.dragonburst.data.DisplayRates { *; }
-keep class com.dfdx047.dragonburst.net.NativeHttp { *; }
-keep class com.dfdx047.dragonburst.net.NativeHttp$* { *; }
-keep class com.dfdx047.dragonburst.drivers.TurnipSupport { *; }
-keep class com.dfdx047.dragonburst.drivers.TurnipSupport$* { *; }
-keep class com.dfdx047.dragonburst.drivers.DriverRepository { *; }

# WorkManager workers instanciados via reflexao
-keep class com.dfdx047.dragonburst.update.UpdateWorker { *; }

# Enums usados em serializacao/keys
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Manter atributos essenciais para Compose / Coroutines
-keepattributes SourceFile,LineNumberTable
-dontwarn kotlin.jvm.functions.**
