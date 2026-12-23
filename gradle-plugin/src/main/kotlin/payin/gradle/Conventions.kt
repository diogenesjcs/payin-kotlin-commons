package payin.gradle

import com.google.cloud.tools.jib.gradle.JibExtension
import dev.detekt.gradle.extensions.DetektExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.credentials.HttpHeaderCredentials
import org.gradle.api.plugins.JavaPluginExtension
import org.gradle.api.plugins.jvm.JvmTestSuite
import org.gradle.api.publish.PublishingExtension
import org.gradle.api.publish.maven.MavenPublication
import org.gradle.authentication.http.HttpHeaderAuthentication
import org.gradle.testing.base.TestingExtension
import org.jetbrains.kotlin.gradle.dsl.KotlinJvmProjectExtension
import org.jlleitschuh.gradle.ktlint.KtlintExtension
import org.springframework.boot.gradle.dsl.SpringBootExtension
import java.util.Properties

private const val JAVA_VERSION = 25

// Mesma build do JDK da estação e do CI (ADR-0038).
private const val BASE_IMAGE =
    "eclipse-temurin:25.0.5.1_2-jre-noble@sha256:e1f573688f5faf6da5726c0edc3a52bfd8b160f512532ba3aa5a37a79d5c9ffb"

/** Usuário do chart service-base. */
private const val RUN_AS = "10001:10001"

internal val versions: Properties by lazy {
    Properties().apply {
        KotlinLibraryPlugin::class.java.getResourceAsStream("/payin/versions.properties").use { load(it) }
    }
}

/** Kotlin, lint, testes e SBOM: o que o pipeline espera de qualquer projeto (spec 008, FR-003). */
internal fun Project.applyKotlinConventions() {
    listOf(
        "org.jetbrains.kotlin.jvm",
        "org.jetbrains.kotlin.plugin.spring",
        "org.jlleitschuh.gradle.ktlint",
        "dev.detekt",
        "org.cyclonedx.bom",
    ).forEach { pluginManager.apply(it) }

    extensions.getByType(KotlinJvmProjectExtension::class.java).apply {
        jvmToolchain(JAVA_VERSION)
        compilerOptions {
            allWarningsAsErrors.set(true)
            freeCompilerArgs.add("-Xjsr305=strict")
        }
    }
    extensions.getByType(KtlintExtension::class.java).version.set("1.8.0")
    extensions.getByType(DetektExtension::class.java).buildUponDefaultConfig.set(true)

    val bom = "org.springframework.boot:spring-boot-dependencies:${versions["springBoot"]}"
    dependencies.add("implementation", dependencies.platform(bom))

    // Testes de unidade em src/test; com contêineres, em src/integrationTest (runner integration).
    val suites = extensions.getByType(TestingExtension::class.java).suites
    val unit = suites.named("test", JvmTestSuite::class.java)
    unit.configure { it.useJUnitJupiter() }
    val integration = suites.register("integrationTest", JvmTestSuite::class.java) { it.useJUnitJupiter() }
    integration.configure { suite ->
        suite.targets.configureEach { target -> target.testTask.configure { it.shouldRunAfter(unit) } }
    }
    listOf("test", "integrationTest").forEach { suite ->
        dependencies.add("${suite}Implementation", dependencies.platform(bom))
        dependencies.add("${suite}Implementation", "io.kotest:kotest-assertions-core:${versions["kotest"]}")
        dependencies.add("${suite}RuntimeOnly", "org.junit.platform:junit-platform-launcher")
    }
    configurations.named("integrationTestImplementation") { it.extendsFrom(configurations.getByName("implementation")) }
    dependencies.add("integrationTestImplementation", this)
    dependencies.add("testImplementation", "io.kotest:kotest-property:${versions["kotest"]}")
    dependencies.add("testImplementation", "io.mockk:mockk:${versions["mockk"]}")
    dependencies.add("testImplementation", "com.tngtech.archunit:archunit-junit5:${versions["archunit"]}")
}

/** Biblioteca publicada no Package Registry do próprio projeto. */
class KotlinLibraryPlugin : Plugin<Project> {
    override fun apply(project: Project): Unit =
        with(project) {
            pluginManager.apply("java-library")
            pluginManager.apply("maven-publish")
            applyKotlinConventions()
            extensions.getByType(JavaPluginExtension::class.java).withSourcesJar()
            extensions.getByType(PublishingExtension::class.java).apply {
                publications.create("maven", MavenPublication::class.java) { publication ->
                    publication.from(components.getByName("java"))
                    // Quem consome recebe versões resolvidas, sem precisar do BOM.
                    publication.versionMapping { mapping ->
                        mapping.allVariants { it.fromResolutionResult() }
                    }
                }
                val api = System.getenv("CI_API_V4_URL") ?: return@apply
                repositories.maven { repo ->
                    repo.name = "gitlab"
                    repo.setUrl("$api/projects/${System.getenv("CI_PROJECT_ID")}/packages/maven")
                    repo.credentials(HttpHeaderCredentials::class.java) {
                        it.name = "Job-Token"
                        it.value = System.getenv("CI_JOB_TOKEN")
                    }
                    repo.authentication { it.create("header", HttpHeaderAuthentication::class.java) }
                }
            }
        }
}

/** Serviço Spring Boot com imagem por Jib, sem Dockerfile (ADR-0023). */
class KotlinServicePlugin : Plugin<Project> {
    override fun apply(project: Project): Unit =
        with(project) {
            pluginManager.apply("org.springframework.boot")
            pluginManager.apply("com.google.cloud.tools.jib")
            applyKotlinConventions()
            // Nome e versão que o /status mostra.
            extensions.getByType(SpringBootExtension::class.java).buildInfo { info ->
                info.excludes.add("time")
            }
            dependencies.add("implementation", "payin.commons:service-starter:${versions["commons"]}")
            dependencies.add("testImplementation", "org.springframework.boot:spring-boot-starter-webmvc-test")
            dependencies.add("testImplementation", "org.springframework.boot:spring-boot-starter-security-test")
            extensions.getByType(JibExtension::class.java).apply {
                from { it.image = BASE_IMAGE }
                container { container ->
                    container.user = RUN_AS
                    container.ports = listOf("8080", "8081")
                    container.jvmFlags =
                        listOf(
                            "-XX:MaxRAMPercentage=60",
                            "-XX:+UseSerialGC",
                            "-XX:+ExitOnOutOfMemoryError",
                            "-Djava.io.tmpdir=/tmp",
                        )
                }
            }
        }
}
