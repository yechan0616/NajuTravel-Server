package app.yechan.naju.domain.auth.service

import app.yechan.naju.domain.auth.config.AdminBootstrapProperties
import app.yechan.naju.global.security.BearerTokenAuthenticator
import org.slf4j.LoggerFactory
import org.springframework.boot.ApplicationArguments
import org.springframework.boot.ApplicationRunner
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.security.core.Authentication
import org.springframework.stereotype.Component

@Component
class SessionAuthenticator(
    private val userSessions: UserSessions,
    private val adminSessions: AdminSessions,
) : BearerTokenAuthenticator {
    override fun authenticate(token: String): Authentication? =
        when {
            token.startsWith(SessionTokens.USER_PREFIX) -> userSessions.authenticate(token)?.toAuthentication()
            token.startsWith(SessionTokens.ADMIN_PREFIX) -> adminSessions.authenticate(token)?.toAuthentication()
            else -> null
        }
}

@Component
class AdministratorBootstrap(
    private val administrators: Administrators,
    private val properties: AdminBootstrapProperties,
) : ApplicationRunner {
    private val log = LoggerFactory.getLogger(javaClass)

    override fun run(args: ApplicationArguments) {
        if (!properties.isConfigured) return
        val created = administrators.createIfNone(properties.email, properties.password)
        if (created) log.info("Created the first administrator")
    }
}

@Component
class AuthHousekeeping(
    private val userSessions: UserSessions,
    private val adminSessions: AdminSessions,
) {
    @Scheduled(cron = "0 0 5 * * *", zone = "Asia/Seoul")
    fun deleteInactiveSessions() {
        userSessions.deleteInactive()
        adminSessions.deleteInactive()
    }
}
