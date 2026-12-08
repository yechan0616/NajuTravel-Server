package app.yechan.naju.domain.auth.service

import app.yechan.naju.domain.auth.config.AuthProperties
import app.yechan.naju.domain.auth.dto.AppleIdentity
import app.yechan.naju.domain.auth.exception.AuthErrorCode
import app.yechan.naju.global.error.BusinessException
import com.nimbusds.jose.RemoteKeySourceException
import org.slf4j.LoggerFactory
import org.springframework.security.oauth2.jwt.BadJwtException
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.security.oauth2.jwt.JwtDecoder
import org.springframework.security.oauth2.jwt.JwtException
import org.springframework.stereotype.Component
import org.springframework.web.client.ResourceAccessException
import java.io.IOException
import java.security.MessageDigest
import java.time.Clock
import java.time.Duration

@Component
class AppleIdentityTokenVerifier(
    private val decoder: JwtDecoder,
    private val properties: AuthProperties,
    private val clock: Clock,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    fun verify(
        identityToken: String,
        rawNonce: String,
    ): AppleIdentity {
        val jwt = decode(identityToken)
        val now = clock.instant()
        val failure =
            when {
                jwt.getClaimAsString("iss") != properties.apple.issuer -> "issuer"
                jwt.audience.orEmpty().none { it in properties.apple.audiences } -> "audience"
                jwt.expiresAt?.plus(CLOCK_SKEW)?.isAfter(now) != true -> "expired"
                jwt.issuedAt?.minus(CLOCK_SKEW)?.isAfter(now) == true -> "issued in the future"
                jwt.getClaimAsString("nonce") != sha256Hex(rawNonce) -> "nonce"
                jwt.subject.isNullOrBlank() -> "subject"
                else -> null
            }
        if (failure != null) {
            log.debug("Apple identity token rejected: {}", failure)
            throw BusinessException(AuthErrorCode.AUTH_APPLE_TOKEN_INVALID)
        }
        return AppleIdentity(
            checkNotNull(jwt.subject),
            jwt.getClaimAsString("email")?.takeIf { it.length <= MAX_EMAIL },
        )
    }

    private fun decode(token: String): Jwt =
        try {
            decoder.decode(token)
        } catch (ex: BadJwtException) {
            log.debug("Apple identity token rejected: {}", ex.message)
            throw BusinessException(AuthErrorCode.AUTH_APPLE_TOKEN_INVALID)
        } catch (ex: JwtException) {
            if (!isKeySourceFailure(ex)) throw BusinessException(AuthErrorCode.AUTH_APPLE_TOKEN_INVALID)
            log.warn("Apple signing keys are unavailable: {}", ex.message)
            throw BusinessException(AuthErrorCode.AUTH_PROVIDER_UNAVAILABLE, cause = ex)
        }

    private fun isKeySourceFailure(ex: Throwable): Boolean =
        generateSequence(ex) { it.cause }.any {
            it is RemoteKeySourceException || it is ResourceAccessException || it is IOException
        }

    private fun sha256Hex(value: String): String =
        MessageDigest.getInstance("SHA-256").digest(value.toByteArray()).joinToString("") { "%02x".format(it) }

    private companion object {
        val CLOCK_SKEW: Duration = Duration.ofSeconds(60)
        const val MAX_EMAIL = 320
    }
}
