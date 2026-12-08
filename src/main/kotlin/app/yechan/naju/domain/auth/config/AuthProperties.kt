package app.yechan.naju.domain.auth.config

import org.springframework.boot.context.properties.ConfigurationProperties
import java.net.URI
import java.time.Duration

@ConfigurationProperties(prefix = "app.auth")
data class AuthProperties(
    val apple: Apple,
    val userSession: SessionPolicy,
    val adminSession: SessionPolicy,
) {
    data class Apple(
        val issuer: String,
        val jwkSetUri: URI,
        val audiences: List<String>,
    ) {
        init {
            require(
                audiences.isNotEmpty() && audiences.none { it.isBlank() },
            ) { "app.auth.apple.audiences must not be empty" }
        }
    }

    data class SessionPolicy(
        val idleTimeout: Duration,
        val absoluteTimeout: Duration,
    ) {
        init {
            require(!idleTimeout.isNegative && !idleTimeout.isZero) { "Session idle timeout must be positive" }
            require(idleTimeout <= absoluteTimeout) { "Session idle timeout must not exceed the absolute timeout" }
        }
    }
}

@ConfigurationProperties(prefix = "app.admin.bootstrap")
data class AdminBootstrapProperties(
    val email: String = "",
    val password: String = "",
) {
    val isConfigured: Boolean get() = email.isNotBlank()

    init {
        require(email.isBlank() == password.isBlank()) { "app.admin.bootstrap email and password must be set together" }
    }

    override fun toString() = "AdminBootstrapProperties(email=$email)"
}
