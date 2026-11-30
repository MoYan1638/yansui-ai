plugins {
    kotlin("jvm") version "2.4.10" apply false
    kotlin("plugin.compose") version "2.4.10" apply false
    id("com.android.application") version "9.5.3" apply false
    // Chaquopy 17.2：Android 内嵌 CPython（MIT 开源，Maven Central），支持 AGP 7.3~9.5.x
    id("com.chaquo.python") version "17.2.0" apply false
}
