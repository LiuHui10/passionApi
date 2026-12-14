import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinVersion

plugins {
    id("java")
    kotlin("jvm") version "2.0.21"
    id("org.jetbrains.intellij.platform") version "2.1.0"
}

group = "com.passionapi"
version = "1.0.2"

repositories {
    mavenCentral()
    intellijPlatform {
        defaultRepositories()
    }
}

dependencies {
    intellijPlatform {
        // 使用本机已安装的 IntelliJ IDEA 作为编译目标，无需再下载一份 IDE。
        // 换机器时改成自己的 IDEA 目录，或改用 intellijIdeaUltimate("2024.3.5")。
        local("D:\\work\\java\\IntelliJ IDEA 2024.3.5")
        bundledPlugin("com.intellij.java")
    }
    // bundledPlugin 在 local 模式下未把 Java PSI 带入 compileClasspath，这里显式补上。
    compileOnly(files("D:\\work\\java\\IntelliJ IDEA 2024.3.5\\plugins\\java\\lib\\java-impl.jar"))
}

intellijPlatform {
    pluginConfiguration {
        version = "1.0.2"
        ideaVersion {
            sinceBuild = "241"
            untilBuild = "253.*"
        }
    }
    buildSearchableOptions = false
}

java {
    // IDEA 2024.1 运行在 JBR 17 上（2024.2 起才是 JBR 21），字节码需按 17 编译才能向下兼容。
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
        // 2024.1 平台自带的 Kotlin stdlib 是 1.9.x，按 1.9 的语言/API 级别编译，避免引用 2.x 才有的符号。
        languageVersion.set(KotlinVersion.KOTLIN_1_9)
        apiVersion.set(KotlinVersion.KOTLIN_1_9)
        freeCompilerArgs.add("-Xjvm-default=all")
    }
}

tasks {
    // 不使用 IntelliJ 的 @NotNull 字节码插桩，跳过 instrumentCode，避免额外下载 instrumentationTools。
    named("instrumentCode") {
        enabled = false
    }
    // 本地打包不需要跑插件配置校验，避免它扫描整份 IDE 拖慢构建。
    named("verifyPluginProjectConfiguration") {
        enabled = false
    }
    buildPlugin {
        archiveBaseName.set("passionApi")
    }
}