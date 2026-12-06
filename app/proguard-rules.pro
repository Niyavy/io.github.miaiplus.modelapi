# LSPosed / libxposed 入口。
# java_init.list 按全名加载这个类，混淆会直接导致模块“装了但不生效”。
-keep class io.github.miaiplus.XiaoAiHook { *; }

# 框架通过基类回调子类；保持继承链与重写方法名。
-keep class * extends io.github.libxposed.api.XposedModule { *; }

# Hook 回调由框架反射调用（beforeHookedMethod / afterHookedMethod）。
-keep class * extends io.github.miaiplus.hook.HookCallback { *; }

# 可选探针：用 Class.forName 按名字查找，找不到会被 catch 忽略，但不能因混淆而误删。
-keep class io.github.miaiplus.HookSmokeProbe { *; }
-keep class io.github.miaiplus.PluginPlatformProbe { *; }

# 模块自己要按名字反射的宿主绑定全部是字符串字面量，不受混淆影响；
# 但 HostCompatibility 的 switch 表必须保持常量折叠后的字符串，避免 R8 改写。
-keepclassmembers class io.github.miaiplus.HostCompatibility {
    public static java.lang.String name(java.lang.String);
}

# Compose / Compose Multiplatform 运行时通过反射访问部分内部符号。
-dontwarn androidx.compose.**
-dontwarn top.yukonga.miuix.**
-dontwarn kotlinx.coroutines.**

# 保留 Kotlin 元数据，Compose 编译器与协程恢复依赖它。
-keep class kotlin.Metadata { *; }
-keepclassmembers class **$WhenMappings {
    <fields>;
}

# 去掉构建期才会用到的调试与源码信息。
-renamesourcefileattribute SourceFile
