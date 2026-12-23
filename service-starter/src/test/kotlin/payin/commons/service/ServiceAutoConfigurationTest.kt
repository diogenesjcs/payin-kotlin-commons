package payin.commons.service

import io.kotest.matchers.collections.shouldNotBeEmpty
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.string.shouldNotContain
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.micrometer.tracing.test.autoconfigure.AutoConfigureTracing
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.system.CapturedOutput
import org.springframework.boot.test.system.OutputCaptureExtension
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.http.MediaType
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import tools.jackson.databind.json.JsonMapper

@SpringBootTest(properties = ["management.tracing.export.otlp.enabled=false"])
@AutoConfigureMockMvc
@AutoConfigureTracing
@ExtendWith(OutputCaptureExtension::class)
class ServiceAutoConfigurationTest(
    @param:Autowired private val mvc: MockMvc,
) {
    private fun withScope(scope: String) = jwt().authorities(SimpleGrantedAuthority("SCOPE_$scope"))

    @Test
    fun `sem token responde 401 em problem+json`() {
        mvc.get("/v1/teste").andExpect {
            status { isUnauthorized() }
            header { string("WWW-Authenticate", "Bearer") }
            content { contentType(MediaType.APPLICATION_PROBLEM_JSON) }
            jsonPath("$.status") { value(401) }
        }
    }

    @Test
    fun `sem o escopo responde 403 em problem+json`() {
        mvc.get("/v1/teste") { with(withScope("outro:read")) }.andExpect {
            status { isForbidden() }
            content { contentType(MediaType.APPLICATION_PROBLEM_JSON) }
        }
    }

    @Test
    fun `status é público`() {
        mvc.get("/status").andExpect {
            status { isOk() }
            jsonPath("$.service") { value("teste") }
        }
    }

    @Test
    fun `erro inesperado não revela o detalhe interno`() {
        val body =
            mvc
                .get("/v1/erro") { with(withScope("x")) }
                .andExpect { status { isInternalServerError() } }
                .andReturn()
                .response.contentAsString
        body shouldNotContain "detalhe interno"
    }

    @Test
    fun `log da requisição é JSON com level e o trace, sem a query string`(output: CapturedOutput) {
        mvc.get("/v1/teste?documento=12345678909") { with(withScope("teste:read")) }.andExpect { status { isOk() } }

        val json = JsonMapper()
        val lines =
            output.out
                .lines()
                .filter { it.startsWith("{") }
                .map { json.readTree(it) }
        val application = lines.filter { it.path("message").asString() == "dentro da requisição" }
        val access = lines.filter { it.path("message").asString() == "requisição atendida" }
        application.shouldNotBeEmpty()
        access.shouldNotBeEmpty()
        access.last().path("level").asString() shouldBe "INFO"
        access.last().path("http.status").asInt() shouldBe 200
        access.last().path("trace_id").asString() shouldNotBe ""
        access.last().path("trace_id") shouldBe application.last().path("trace_id")
        application.last().path("span_id").asString() shouldNotBe ""
        output.out shouldNotContain "12345678909"
    }
}
