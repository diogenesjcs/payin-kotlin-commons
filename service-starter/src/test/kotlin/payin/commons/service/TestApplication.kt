package payin.commons.service

import org.slf4j.LoggerFactory
import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RestController

@SpringBootApplication
class TestApplication

@RestController
class TestController {
    private val log = LoggerFactory.getLogger(javaClass)

    @GetMapping("/v1/teste")
    @PreAuthorize("hasAuthority('SCOPE_teste:read')")
    fun ok(): Map<String, String> {
        log.info("dentro da requisição")
        return mapOf("ok" to "sim")
    }

    @GetMapping("/v1/erro")
    fun fail(): Nothing = error("detalhe interno")
}
