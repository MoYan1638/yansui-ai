# 言岁AI R8 保守 keep 规则
# 原则：宁可少压 1MB，不碰运行时反射面。压缩收益主要来自 Compose/M3/协程等库代码，
# 业务层全部保留，避免序列化/反射/网络栈被裁剪出难排查的运行时崩溃。

# ---- 业务层整体保留（core 纯 Kotlin 模块走 kotlinx.serialization 反射式序列化）----
-keep class com.mobileagent.core.** { *; }
-keep class com.mobileagent.app.** { *; }

# ---- kotlinx.serialization（自带 consumer 见则，这里补底防插件版本差异）----
-keepclassmembers class * implements kotlinx.serialization.KSerializer { *; }
-keep,includedescriptorclasses class com.mobileagent.**$$serializer { *; }

# ---- Chaquopy（Python 运行时，自带 consumer 规则； JNI 注册类名不能被改）----
-keep class com.chaquo.python.** { *; }

# ---- JNI：本地库通过类名/方法名注册，不能混淆 ----
-keepclasseswithmembernames class * { native <methods>; }

# ---- 枚举 values/valueOf 反射访问（SomeEnum.values() 被框架反射调用时需要）----
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# ---- Compose/协程一般无需额外规则，R8 元数据由 AGP 处理 ----
# 崩溃堆栈还原映射文件：app-android/build/outputs/mapping/release/mapping.txt（发版归档！）
