import org.gradle.jvm.toolchain.JavaLanguageVersion
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

plugins {
    alias(libs.plugins.spring.boot)
    alias(libs.plugins.ktlint)
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.spring)
}

group = "no.nav.syfo"
version = "1.0.0"
description = "aktivitetskrav-backend"

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(25))
    }
}

kotlin {
    jvmToolchain(25)
}

repositories {
    mavenCentral()
    maven {
        url = uri("https://github-package-registry-mirror.gc.nav.no/cached/maven-release")
    }
}

dependencies {
    implementation(platform(org.springframework.boot.gradle.plugin.SpringBootPlugin.BOM_COORDINATES))

    constraints {
        implementation(libs.lz4.java) {
            because("GHSA-mcr4-qmvw-px4g, GHSA-gm45-99xc-r7wv, GHSA-343h-94h5-c4wr, GHSA-48mj-8f7c-7qfm")
        }
        implementation(libs.snappy.java) {
            because("GHSA-gwq9-9ffj-mvrv, GHSA-q233-g92q-qxp6, GHSA-xqrx-qh46-34m7")
        }
    }

    constraints {
        lockConstraintToVersion(dependencyVersion = springBootVersion(), lockToVersion = "4.2.0") {
            implementation(libs.tomcat.embed.core) {
                because("CVE in lower versions")
            }
            implementation(libs.tomcat.embed.el) {
                because("CVE in lower versions")
            }
            implementation(libs.tomcat.embed.websocket) {
                because("CVE in lower versions")
            }
        }
    }

    implementation("org.springframework.boot:spring-boot-starter")
    implementation("org.jetbrains.kotlin:kotlin-reflect")
    implementation("org.jetbrains.kotlin:kotlin-stdlib-jdk8")
    implementation("org.springframework.boot:spring-boot-starter-webmvc")
    implementation("org.springframework.kafka:spring-kafka")
    implementation("org.springframework.kafka:spring-kafka-test")
    implementation("org.springframework.boot:spring-boot-starter-data-jdbc")
    implementation("org.springframework.boot:spring-boot-starter-flyway")
    implementation(libs.token.client.spring)
    implementation(libs.token.validation.spring)
    implementation("org.slf4j:slf4j-api")
    implementation("org.springframework.boot:spring-boot-starter-logging")
    implementation(libs.logstash.logback.encoder)
    implementation("tools.jackson.core:jackson-databind")
    implementation("tools.jackson.module:jackson-module-kotlin")
    implementation("org.postgresql:postgresql")
    implementation("org.flywaydb:flyway-core")
    implementation("org.flywaydb:flyway-database-postgresql")
    implementation("org.hibernate.validator:hibernate-validator")
    implementation(libs.hikari)

    implementation("org.springframework.boot:spring-boot-starter-actuator")
    implementation("io.micrometer:micrometer-registry-prometheus")

    testImplementation(libs.token.validation.spring.test)
    testImplementation(libs.mockk)
    testImplementation(libs.kotest.runner.junit5.jvm)
    testImplementation(libs.kotest.assertions.core)
    testImplementation(libs.kotest.property)
    testImplementation(libs.kotest.assertions.ktor)
    testImplementation("org.springframework.boot:spring-boot-starter-test") {
        exclude(module = "junit")
    }
    testImplementation(libs.h2)
}

tasks {

    extra["snakeyaml.version"] = "2.2"

    named<org.springframework.boot.gradle.tasks.bundling.BootJar>("bootJar") {
        this.archiveFileName.set("app.jar")
    }

    withType<KotlinCompile> {
        compilerOptions {
            freeCompilerArgs.set(listOf("-Xjsr305=strict"))
            jvmTarget.set(JvmTarget.JVM_25)
            if (System.getenv("CI") == "true") {
                compilerOptions.allWarningsAsErrors.set(true)
            }
        }
    }

    named<Jar>("jar") {
        enabled = false
    }

    named("check") {
        dependsOn("ktlintCheck")
    }

    withType<Test> {
        useJUnitPlatform()
        testLogging {
            events("STANDARD_OUT", "STARTED", "PASSED", "FAILED", "SKIPPED")
            exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
        }
    }
}

fun DependencyConstraintHandlerScope.lockConstraintToVersion(
    dependencyVersion: String,
    lockToVersion: String,
    block: DependencyConstraintHandlerScope.() -> Unit
) {
    if (dependencyVersion == lockToVersion) {
        block()
    } else {
        throw GradleException(
            "Dependency locked to: $lockToVersion. " +
                "Current version: $dependencyVersion. " +
                "Remove override or bump locked version.",
        )
    }
}

fun springBootVersion(): String = org.springframework.boot.gradle.plugin.SpringBootPlugin::class.java
    .`package`.implementationVersion
