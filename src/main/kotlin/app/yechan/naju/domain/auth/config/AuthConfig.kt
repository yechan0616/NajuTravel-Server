package app.yechan.naju.domain.auth.config

import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.http.client.SimpleClientHttpRequestFactory
import org.springframework.security.crypto.argon2.Argon2PasswordEncoder
import org.springframework.security.crypto.password.DelegatingPasswordEncoder
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.security.oauth2.core.OAuth2TokenValidator
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.security.oauth2.jwt.JwtDecoder
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder
import org.springframework.web.client.RestTemplate
import java.time.Duration

@Configuration(proxyBeanMethods = false)
class AuthConfig {
    @Bean
    fun passwordEncoder(): PasswordEncoder =
        DelegatingPasswordEncoder(ARGON2, mapOf(ARGON2 to Argon2PasswordEncoder.defaultsForSpringSecurity_v5_8()))

    // Signature only: claims are checked by AppleIdentityTokenVerifier against the injected Clock.
    @Bean
    fun appleJwtDecoder(properties: AuthProperties): JwtDecoder {
        val requestFactory =
            SimpleClientHttpRequestFactory().apply {
                setConnectTimeout(TIMEOUT)
                setReadTimeout(TIMEOUT)
            }
        return NimbusJwtDecoder
            .withJwkSetUri(properties.apple.jwkSetUri.toString())
            .jwsAlgorithm(SignatureAlgorithm.RS256)
            .restOperations(RestTemplate(requestFactory))
            .build()
            .apply { setJwtValidator(OAuth2TokenValidator<Jwt> { OAuth2TokenValidatorResult.success() }) }
    }

    private companion object {
        const val ARGON2 = "argon2"
        val TIMEOUT: Duration = Duration.ofSeconds(3)
    }
}
