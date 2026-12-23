package payin.commons.service

import org.springframework.boot.EnvironmentPostProcessor
import org.springframework.boot.SpringApplication
import org.springframework.core.env.ConfigurableEnvironment
import org.springframework.core.io.ClassPathResource
import org.springframework.core.io.support.ResourcePropertySource

/** Carrega `payin-defaults.properties` antes do sistema de log, com a menor precedência. */
class DefaultsPostProcessor : EnvironmentPostProcessor {
    override fun postProcessEnvironment(
        environment: ConfigurableEnvironment,
        application: SpringApplication,
    ) {
        environment.propertySources.addLast(
            ResourcePropertySource("payin-defaults", ClassPathResource("payin-defaults.properties")),
        )
    }
}
