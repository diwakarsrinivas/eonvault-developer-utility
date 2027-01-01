import org.jetbrains.intellij.platform.gradle.IntelliJPlatformType
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinVersion

plugins {
    id("java")
    id("org.jetbrains.kotlin.jvm") version "2.0.21"
    id("org.jetbrains.intellij.platform") version "2.1.0"
    id("org.jlleitschuh.gradle.ktlint") version "12.1.1"
    id("jacoco")
}

group = "com.eonvault"
version = "0.1.0"

repositories {
    mavenCentral()
    intellijPlatform {
        defaultRepositories()
    }
}

dependencies {
    intellijPlatform {
        intellijIdeaCommunity("2024.3")
        instrumentationTools()
        pluginVerifier()
        zipSigner()
    }

    implementation("com.fasterxml.jackson.core:jackson-core:2.18.2")
    implementation("org.yaml:snakeyaml:2.3")

    testImplementation(kotlin("test"))
}

kotlin {
    compilerOptions {
        // The oldest supported IDE, 2023.1, runs on Java 17 and brings Kotlin 1.8.
        jvmTarget.set(JvmTarget.JVM_17)
        apiVersion.set(KotlinVersion.KOTLIN_1_8)
        // Without jvm-default, Kotlin adds calls to deprecated platform methods to classes such as tool window factories.
        freeCompilerArgs.addAll("-Xjsr305=strict", "-Xjvm-default=all")
    }
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(21))
    }
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

intellijPlatform {
    pluginConfiguration {
        name = "Eonvault Developer Utility"
        id = "com.eonvault.developer.utility"
        version = project.version.toString()

        ideaVersion {
            sinceBuild = "231"
            // No upper bound, so new IDE releases can install the plugin.
            untilBuild = provider { null }
        }

        description =
            """
            <p>Convert and validate JSON and YAML, and summarize log files, without leaving the IDE.
            Your data stays on your computer.</p>
            <ul>
                <li><b>Open File:</b> open a JSON, YAML, or log file in the editor.</li>
                <li><b>Convert Structured Data:</b> turn JSON into YAML, or YAML into JSON.</li>
                <li><b>Validate Structured Data:</b> find the line and column of the first error.</li>
                <li><b>Analyze Logs:</b> count log levels, exceptions, and repeated messages.</li>
            </ul>
            <p>Click the Eonvault icon in the right side bar, or use Tools &gt; Eonvault Developer Utility.
            Commands work on the selected text, or on the whole open file.</p>
            <p><a href="https://github.com/diwakarsrinivas/eonvault-developer-utility/issues">Report a problem</a> |
            <a href="https://github.com/diwakarsrinivas/eonvault-developer-utility">Source code</a></p>
            """.trimIndent()

        // Shown as "What's New" on JetBrains Marketplace. Keep it in step with CHANGELOG.md.
        changeNotes =
            """
            <p>First version on JetBrains Marketplace, for IDEs from 2023.1 onwards.</p>
            <ul>
                <li>Convert JSON to YAML and YAML to JSON, keeping key order and number precision.</li>
                <li>Validate JSON and YAML, with the line and column of the first error.</li>
                <li>Summarize log levels, exceptions, and repeated messages in a log.</li>
                <li>Open JSON, YAML, and log files from the Eonvault panel.</li>
            </ul>
            """.trimIndent()

        vendor {
            name = "Eonvault"
            url = "https://diwakarsrinivas.github.io/eonvault-developer-utility/"
        }
    }

    // The key stays on the maintainer's computer. Without it, signPlugin is skipped.
    signing {
        val keys = File(System.getProperty("user.home"), ".eonvault-signing")
        if (keys.resolve("private.pem").exists()) {
            certificateChainFile = keys.resolve("chain.crt")
            privateKeyFile = keys.resolve("private.pem")
        }
    }

    pluginVerification {
        ides {
            // Not recommended(): it looks for IntelliJ IDEA Community 2025.3, which JetBrains doesn't publish.
            // This Gradle plugin version silently skips 2023.x IDEs. Check 2023.1 with the verifier command line.
            ide(IntelliJPlatformType.IntellijIdeaCommunity, "2024.3")
            ide(IntelliJPlatformType.IntellijIdeaUltimate, "2026.3.2")
        }
    }
}

tasks {
    test {
        useJUnitPlatform()
        // The IntelliJ test class loader gives classes no location, and JaCoCo skips those by default.
        extensions.configure<JacocoTaskExtension> {
            isIncludeNoLocationClasses = true
            excludes = listOf("jdk.internal.*")
        }
        finalizedBy(jacocoTestReport)
    }

    buildPlugin {
        dependsOn("check")
    }

    jacocoTestReport {
        dependsOn(test)
        reports {
            xml.required.set(true)
            html.required.set(true)
        }
    }

    check {
        dependsOn("ktlintCheck")
    }
}
