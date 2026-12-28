import org.jetbrains.kotlin.gradle.dsl.JvmTarget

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
        jvmTarget.set(JvmTarget.JVM_21)
        freeCompilerArgs.addAll("-Xjsr305=strict")
    }
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(21))
    }
}

intellijPlatform {
    pluginConfiguration {
        name = "Eonvault Developer Utility"
        id = "com.eonvault.developer.utility"
        version = project.version.toString()

        ideaVersion {
            sinceBuild = "243"
            // No upper bound, so new IDE releases can install the plugin.
            untilBuild = provider { null }
        }

        description =
            """
            <p>Developer Utility plugin for JSON/YAML transforms, validation, log analysis, and data tooling.</p>
            """.trimIndent()

        vendor {
            name = "Eonvault"
        }
    }

    pluginVerification {
        ides {
            recommended()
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
