package payin.commons.service

import io.kotest.assertions.nondeterministic.eventually
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldNotContain
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.Test
import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.builder.SpringApplicationBuilder
import org.testcontainers.containers.GenericContainer
import org.testcontainers.containers.wait.strategy.Wait
import org.testcontainers.images.builder.Transferable
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse.BodyHandlers
import java.time.Duration
import kotlin.time.Duration.Companion.seconds

@SpringBootApplication
class TelemetryApplication

/** O span chega por OTLP ao mesmo coletor do cluster, configurado só pelas variáveis que o chart define. */
class TelemetryIntegrationTest {
    @Test
    fun `span da requisição chega ao coletor com o nome do serviço`() {
        val endpoint = "http://${collector.host}:${collector.getMappedPort(OTLP_HTTP)}"
        val application =
            SpringApplicationBuilder(TelemetryApplication::class.java).run(
                "--server.port=0",
                "--spring.application.name=telemetria",
                "--management.opentelemetry.otlp.endpoint=$endpoint",
                "--management.opentelemetry.tracing.export.schedule-delay=200ms",
            )
        application.use {
            val port = it.environment.getProperty("local.server.port")
            val request = HttpRequest.newBuilder(URI("http://localhost:$port/status")).build()
            HttpClient.newHttpClient().send(request, BodyHandlers.ofString()).body() shouldContain "telemetria"
            runBlocking {
                eventually(20.seconds) {
                    collector.logs shouldContain "service.name: Str(telemetria)"
                    collector.logs shouldContain "http get /status"
                }
            }
            collector.logs shouldNotContain "security filterchain"
        }
    }

    companion object {
        private const val OTLP_HTTP = 4318
        private val config =
            """
            receivers: {otlp: {protocols: {http: {endpoint: "0.0.0.0:4318"}}}}
            exporters: {debug: {verbosity: detailed}}
            service: {pipelines: {traces: {receivers: [otlp], exporters: [debug]}}}
            """.trimIndent()

        private val collector =
            GenericContainer("otel/opentelemetry-collector-k8s:0.167.0")
                .withCopyToContainer(Transferable.of(config), "/etc/otelcol/config.yaml")
                .withCommand("--config=/etc/otelcol/config.yaml")
                .withStartupAttempts(1)
                .withExposedPorts(OTLP_HTTP)
                .waitingFor(Wait.forLogMessage(".*Everything is ready.*", 1).withStartupTimeout(Duration.ofSeconds(30)))
                .apply { start() }

        @JvmStatic
        @AfterAll
        fun stop() = collector.stop()
    }
}
