package app.yechan.naju.support

import com.nimbusds.jose.JWSAlgorithm
import com.nimbusds.jose.JWSHeader
import com.nimbusds.jose.crypto.RSASSASigner
import com.nimbusds.jwt.JWTClaimsSet
import com.nimbusds.jwt.SignedJWT
import org.springframework.boot.test.context.TestConfiguration
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Primary
import org.springframework.security.oauth2.core.OAuth2TokenValidator
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.security.oauth2.jwt.JwtDecoder
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.MessageDigest
import java.security.interfaces.RSAPublicKey
import java.time.Duration
import java.time.Instant
import java.util.Date

@TestConfiguration(proxyBeanMethods = false)
class FakeAppleConfiguration {
    @Bean
    @Primary
    fun fakeAppleJwtDecoder(): JwtDecoder =
        NimbusJwtDecoder
            .withPublicKey(FakeApple.keys.public as RSAPublicKey)
            .build()
            .apply { setJwtValidator(OAuth2TokenValidator<Jwt> { OAuth2TokenValidatorResult.success() }) }
}

object FakeApple {
    const val AUDIENCE = "app.yechan.naju.test"
    const val ISSUER = "https://appleid.apple.com"
    const val RAW_NONCE = "nonce-0123456789abcdef"

    val keys: KeyPair = generate()

    fun token(
        subject: String = "001234.apple-user",
        nonce: String = hash(RAW_NONCE),
        audience: String = AUDIENCE,
        issuer: String = ISSUER,
        expiresAt: Instant = Instant.now().plus(Duration.ofMinutes(10)),
        email: String? = null,
        signingKeys: KeyPair = keys,
    ): String {
        val claims =
            JWTClaimsSet
                .Builder()
                .issuer(issuer)
                .audience(audience)
                .subject(subject)
                .issueTime(Date.from(Instant.now()))
                .expirationTime(Date.from(expiresAt))
                .claim("nonce", nonce)
                .apply { if (email != null) claim("email", email) }
                .build()
        return SignedJWT(
            JWSHeader(JWSAlgorithm.RS256),
            claims,
        ).apply { sign(RSASSASigner(signingKeys.private)) }.serialize()
    }

    fun hash(value: String): String =
        MessageDigest.getInstance("SHA-256").digest(value.toByteArray()).joinToString("") {
            "%02x".format(it)
        }

    fun generate(): KeyPair = KeyPairGenerator.getInstance("RSA").apply { initialize(2048) }.generateKeyPair()
}
