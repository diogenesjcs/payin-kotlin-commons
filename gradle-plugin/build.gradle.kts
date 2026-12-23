import org.jetbrains.kotlin.gradle.dsl.KotlinVersion

plugins {
    `java-gradle-plugin`
    `maven-publish`
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.ktlint)
}

group = "payin.commons"
version = providers.gradleProperty("version").getOrElse("0.0.0-dev")

kotlin {
    jvmToolchain(25)
    // O Gradle carrega o plugin com o Kotlin que ele embute.
    compilerOptions {
        languageVersion = KotlinVersion.KOTLIN_2_3
        apiVersion = KotlinVersion.KOTLIN_2_3
    }
}

dependencies {
    implementation(libs.plugin.kotlin)
    implementation(libs.plugin.kotlin.allopen)
    implementation(libs.plugin.spring.boot)
    implementation(libs.plugin.ktlint)
    implementation(libs.plugin.detekt)
    implementation(libs.plugin.jib)
    implementation(libs.plugin.cyclonedx)
}

// Versões que o plugin aplica nos projetos, lidas do mesmo catálogo.
val versions =
    tasks.register<WriteProperties>("payinVersions") {
        destinationFile = layout.buildDirectory.file("generated/payin/versions.properties")
        property("commons", project.version.toString())
        property("springBoot", libs.versions.spring.boot)
        property("kotest", libs.versions.kotest)
        property("mockk", libs.versions.mockk)
        property("archunit", libs.versions.archunit)
    }
tasks.processResources { from(versions) { into("payin") } }

gradlePlugin {
    plugins {
        create("library") {
            id = "payin.kotlin-library"
            implementationClass = "payin.gradle.KotlinLibraryPlugin"
        }
        create("service") {
            id = "payin.kotlin-service"
            implementationClass = "payin.gradle.KotlinServicePlugin"
        }
    }
}

ktlint { version = "1.8.0" }

publishing {
    repositories {
        System.getenv("CI_API_V4_URL")?.let { api ->
            maven {
                name = "gitlab"
                url = uri("$api/projects/${System.getenv("CI_PROJECT_ID")}/packages/maven")
                credentials(HttpHeaderCredentials::class) {
                    name = "Job-Token"
                    value = System.getenv("CI_JOB_TOKEN")
                }
                authentication { create<HttpHeaderAuthentication>("header") }
            }
        }
    }
}
