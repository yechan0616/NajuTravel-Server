package app.yechan.naju.global.config

import io.swagger.v3.oas.models.Components
import io.swagger.v3.oas.models.OpenAPI
import io.swagger.v3.oas.models.info.Info
import io.swagger.v3.oas.models.security.SecurityRequirement
import io.swagger.v3.oas.models.security.SecurityScheme
import org.springdoc.core.models.GroupedOpenApi
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration(proxyBeanMethods = false)
class OpenApiConfig {
    @Bean
    fun openApi(): OpenAPI =
        OpenAPI()
            .info(Info().title("Naju travel API").version("v1"))
            .components(
                Components().addSecuritySchemes(
                    BEARER,
                    SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer"),
                ),
            )

    @Bean
    fun publicApi(): GroupedOpenApi = group("public", "/api/v1/public/**", isSecured = false)

    @Bean
    fun appApi(): GroupedOpenApi = group("app", "/api/v1/auth/**", "/api/v1/me", "/api/v1/me/**")

    @Bean
    fun adminApi(): GroupedOpenApi = group("admin", "/api/v1/admin/**")

    private fun group(
        name: String,
        vararg paths: String,
        isSecured: Boolean = true,
    ): GroupedOpenApi =
        GroupedOpenApi
            .builder()
            .group(name)
            .pathsToMatch(*paths)
            .apply {
                if (isSecured) addOpenApiCustomizer { it.addSecurityItem(SecurityRequirement().addList(BEARER)) }
            }.build()

    private companion object {
        const val BEARER = "bearer"
    }
}
