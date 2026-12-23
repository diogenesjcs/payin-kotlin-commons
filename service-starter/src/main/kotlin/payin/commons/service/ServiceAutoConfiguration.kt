package payin.commons.service

import org.springframework.beans.factory.ObjectProvider
import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.autoconfigure.AutoConfiguration
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean
import org.springframework.boot.context.properties.ConfigurationProperties
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.boot.info.BuildProperties
import org.springframework.boot.security.oauth2.server.resource.autoconfigure.OAuth2ResourceServerAutoConfiguration
import org.springframework.boot.web.servlet.FilterRegistrationBean
import org.springframework.context.annotation.Bean
import org.springframework.core.Ordered
import org.springframework.http.client.JdkClientHttpRequestFactory
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.http.SessionCreationPolicy
import org.springframework.security.oauth2.jwt.JwtDecoder
import org.springframework.security.oauth2.jwt.JwtValidators
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder
import org.springframework.security.web.SecurityFilterChain
import org.springframework.web.client.RestTemplate
import java.net.http.HttpClient
import java.nio.file.Path
import java.time.Duration

/**
 * @property issuer emissor aceito nos tokens
 * @property caFile CA local em PEM para falar com o emissor; vazio usa as CAs do JDK
 */
@ConfigurationProperties("payin.security")
data class SecurityProperties(
    val issuer: String,
    val caFile: String = "",
)

/** Comportamento comum dos serviços payin (spec 008, FR-002). Cada peça cede lugar a um bean do serviço. */
@AutoConfiguration(before = [OAuth2ResourceServerAutoConfiguration::class])
@EnableConfigurationProperties(SecurityProperties::class)
@EnableMethodSecurity
class ServiceAutoConfiguration {
    /** Só `/status` e a porta de gestão dispensam token; os escopos são conferidos com `@PreAuthorize`. */
    @Bean
    @ConditionalOnMissingBean
    fun securityFilterChain(
        http: HttpSecurity,
        problems: SecurityProblems,
    ): SecurityFilterChain =
        http
            // API sem cookie: o token vai no cabeçalho, então não há CSRF a proteger.
            .csrf { it.disable() }
            .sessionManagement { it.sessionCreationPolicy(SessionCreationPolicy.STATELESS) }
            .authorizeHttpRequests {
                it.requestMatchers("/status", "/actuator/health/**").permitAll()
                it.anyRequest().authenticated()
            }.oauth2ResourceServer {
                it.jwt { }
                it.authenticationEntryPoint(problems)
                it.accessDeniedHandler(problems)
            }.exceptionHandling {
                it.authenticationEntryPoint(problems)
                it.accessDeniedHandler(problems)
            }.build()

    /**
     * Chaves buscadas na primeira chamada: o serviço sobe com o Keycloak fora do ar. O `NimbusJwtDecoder` 7.x só
     * aceita `RestOperations`, e o `RestTemplate` é a única implementação que o Spring traz: daí a depreciação.
     */
    @Suppress("DEPRECATION")
    @Bean
    @ConditionalOnMissingBean
    fun jwtDecoder(properties: SecurityProperties): JwtDecoder {
        val client = HttpClient.newBuilder().connectTimeout(TIMEOUT)
        if (properties.caFile.isNotBlank()) client.sslContext(sslContextOf(Path.of(properties.caFile)))
        val requests = JdkClientHttpRequestFactory(client.build()).apply { setReadTimeout(TIMEOUT) }
        return NimbusJwtDecoder
            .withJwkSetUri("${properties.issuer}/protocol/openid-connect/certs")
            .restOperations(RestTemplate(requests))
            .build()
            .apply { setJwtValidator(JwtValidators.createDefaultWithIssuer(properties.issuer)) }
    }

    @Bean
    fun securityProblems() = SecurityProblems()

    @Bean
    fun problemAdvice() = ProblemAdvice()

    @Bean
    fun statusController(
        @Value("\${spring.application.name}") name: String,
        build: ObjectProvider<BuildProperties>,
    ) = StatusController(name, build.ifAvailable?.version ?: "dev")

    /** Dentro da observação HTTP (que é a primeira), para o log sair com o trace. */
    @Bean
    fun requestLog(): FilterRegistrationBean<RequestLogFilter> {
        val registration = FilterRegistrationBean(RequestLogFilter())
        registration.order = Ordered.HIGHEST_PRECEDENCE + AFTER_OBSERVATION
        return registration
    }

    private companion object {
        val TIMEOUT: Duration = Duration.ofSeconds(3)
        const val AFTER_OBSERVATION = 10
    }
}
