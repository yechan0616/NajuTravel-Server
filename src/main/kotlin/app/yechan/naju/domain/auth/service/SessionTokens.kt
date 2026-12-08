package app.yechan.naju.domain.auth.service

import org.springframework.stereotype.Component
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64

class SessionToken(
    val raw: String,
    val hash: ByteArray,
)

@Component
class SessionTokens {
    private val random = SecureRandom()

    fun issue(prefix: String): SessionToken {
        val bytes = ByteArray(TOKEN_BYTES).also(random::nextBytes)
        val raw = prefix + Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
        return SessionToken(raw, hash(raw))
    }

    fun hash(raw: String): ByteArray = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray())

    companion object {
        const val USER_PREFIX = "nu_"
        const val ADMIN_PREFIX = "na_"
        private const val TOKEN_BYTES = 32
    }
}
