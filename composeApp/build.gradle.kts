
plugins {
    kotlin("jvm") version "2.4.20"
    id("org.jetbrains.compose") version "1.13.0"
    id("org.jetbrains.kotlin.plugin.compose") version "2.4.20"
}

group = "dev.materialclient"
version = "1.2.0"

// Версия библиотек Compose: обязана совпадать с версией плагина org.jetbrains.compose выше.
val composeVersion = "1.13.0"
// Корутины: core и swing обязаны быть одной версии.
val coroutinesVersion = "1.10.2"

dependencies {
    // Библиотеки Compose указаны напрямую: короткие записи вида compose.material3 в новых версиях устарели.
    // Нативные библиотеки отрисовки (Skiko) для Windows приходят вместе с ui, отдельно их добавлять не нужно.
    implementation("org.jetbrains.compose.runtime:runtime:$composeVersion")
    implementation("org.jetbrains.compose.ui:ui:$composeVersion")
    implementation("org.jetbrains.compose.foundation:foundation:$composeVersion")
    implementation("org.jetbrains.compose.animation:animation:$composeVersion")
    implementation("org.jetbrains.compose.material3:material3:$composeVersion")
    // Набор иконок больше не обновляется: последняя версия 1.7.3, она работает и с новым Compose.
    implementation("org.jetbrains.compose.material:material-icons-extended:1.7.3")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:$coroutinesVersion")
    // Dispatchers.Main для desktop UI на Swing EDT; версия совпадает с coroutines-core
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-swing:$coroutinesVersion")
    implementation("com.google.code.gson:gson:2.11.0")

    // Для управления оформлением заголовка Windows
    implementation("net.java.dev.jna:jna:5.15.0")
    implementation("org.jetbrains.runtime:jbr-api:1.9.0")
}

// JetBrains Runtime: в нём своя шапка окна поддерживается самой системой.
kotlin {
    jvmToolchain {
        languageVersion.set(JavaLanguageVersion.of(21))
        vendor.set(JvmVendorSpec.JETBRAINS)
    }
}

val jetbrainsRuntime = javaToolchains.launcherFor {
    languageVersion.set(JavaLanguageVersion.of(21))
    vendor.set(JvmVendorSpec.JETBRAINS)
}

compose.desktop {
    application {
        mainClass = "dev.materialclient.MainKt"
        // Запуск и упаковка тоже должны идти на JetBrains Runtime.
        javaHome = jetbrainsRuntime.get().metadata.installationPath.asFile.absolutePath

        // Ограничиваем память лаунчера: без этого Java может занять до четверти всей памяти компьютера.
        // На саму игру не влияет, она запускается отдельно.
        jvmArgs += listOf(
            "-Xms48m", "-Xmx320m",
            // Меньше запаса под служебные нужды самой Java.
            "-XX:ReservedCodeCacheSize=64m", "-Xss512k", "-XX:+UseStringDeduplication",
            // Быстрее "разогревается" после запуска.
            "-XX:TieredStopAtLevel=1",
            "-XX:+UseSerialGC",
            "-XX:MinHeapFreeRatio=5", "-XX:MaxHeapFreeRatio=15"
        )

        nativeDistributions {
            targetFormats(
                org.jetbrains.compose.desktop.application.dsl.TargetFormat.Exe,
                org.jetbrains.compose.desktop.application.dsl.TargetFormat.Msi
            )
            packageName = "Material Client"
            // Формат x.y.z обязателен для установщика Windows. Бета-метка добавляется в имя файла при выкладке.
            packageVersion = "1.2.0"
            description = "Material Client — Minecraft launcher"
            vendor = "Material Client"
            // Нужны, чтобы лаунчер узнавал объём оперативной памяти для автоподбора -Xmx.
            // jdk.crypto.ec и java.naming нужны для HTTPS (Mojang, Modrinth): без них в собранной версии
            // соединение с сайтами падает, хотя из Gradle всё работает.
            modules("java.management", "jdk.management", "jdk.crypto.ec", "java.naming", "jdk.unsupported")

            windows {
                iconFile.set(project.file("packaging/icon.ico"))
                menuGroup = "Material Client"
                shortcut = true
                dirChooser = true
                // Установка без прав администратора, в профиль пользователя.
                perUserInstall = true
                // Постоянный идентификатор: по нему новая версия обновляет старую, а не ставится рядом.
                upgradeUuid = "6f1f6d0c-3a52-4d1b-9a1e-7b5c2d9e4a10"
            }
        }
    }
}
