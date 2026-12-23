package payin.commons.service

import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.slf4j.LoggerFactory
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.http.ProblemDetail
import org.springframework.security.access.AccessDeniedException
import org.springframework.security.core.AuthenticationException
import org.springframework.security.web.AuthenticationEntryPoint
import org.springframework.security.web.access.AccessDeniedHandler
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.web.filter.OncePerRequestFilter
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler

private const val NANOS_PER_MILLI = 1_000_000

data class Status(
    val service: String,
    val version: String,
)

/** Público: nome e versão, para o smoke do pipeline saber o que está no ar. */
@RestController
class StatusController(
    name: String,
    version: String,
) {
    private val status = Status(name, version)

    @GetMapping("/status")
    fun status() = status
}

/** 401 e 403 em `application/problem+json`, sem dizer o motivo exato a quem chama. */
class SecurityProblems :
    AuthenticationEntryPoint,
    AccessDeniedHandler {
    override fun commence(
        request: HttpServletRequest,
        response: HttpServletResponse,
        exception: AuthenticationException,
    ) {
        response.setHeader("WWW-Authenticate", "Bearer")
        response.write(HttpStatus.UNAUTHORIZED)
    }

    override fun handle(
        request: HttpServletRequest,
        response: HttpServletResponse,
        exception: AccessDeniedException,
    ) = response.write(HttpStatus.FORBIDDEN)

    private fun HttpServletResponse.write(code: HttpStatus) {
        status = code.value()
        contentType = MediaType.APPLICATION_PROBLEM_JSON_VALUE
        writer.write("""{"title":"${code.reasonPhrase}","status":${code.value()}}""")
    }
}

/** Erros não tratados viram 500 sem detalhe interno; o motivo fica no log, junto do trace. */
@RestControllerAdvice
class ProblemAdvice : ResponseEntityExceptionHandler() {
    private val log = LoggerFactory.getLogger(javaClass)

    // O Spring Security responde estas; engolir aqui trocaria 401 e 403 por 500.
    @ExceptionHandler(AccessDeniedException::class, AuthenticationException::class)
    fun security(exception: RuntimeException): Nothing = throw exception

    @ExceptionHandler(Exception::class)
    fun unexpected(exception: Exception): ProblemDetail {
        log.error("erro não tratado", exception)
        return ProblemDetail.forStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    }
}

/** Uma linha por requisição, sem query string nem corpo: podem trazer dado sensível (constituição, P4). */
class RequestLogFilter : OncePerRequestFilter() {
    private val log = LoggerFactory.getLogger(javaClass)

    override fun shouldNotFilter(request: HttpServletRequest) = request.requestURI.startsWith("/actuator")

    override fun doFilterInternal(
        request: HttpServletRequest,
        response: HttpServletResponse,
        chain: FilterChain,
    ) {
        val start = System.nanoTime()
        try {
            chain.doFilter(request, response)
        } finally {
            log
                .atInfo()
                .addKeyValue("http.method", request.method)
                .addKeyValue("http.path", request.requestURI)
                .addKeyValue("http.status", response.status)
                .addKeyValue("duration_ms", (System.nanoTime() - start) / NANOS_PER_MILLI)
                .log("requisição atendida")
        }
    }
}
