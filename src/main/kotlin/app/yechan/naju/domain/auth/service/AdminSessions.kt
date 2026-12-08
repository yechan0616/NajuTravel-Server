package app.yechan.naju.domain.auth.service

import app.yechan.naju.domain.auth.config.AuthProperties
import app.yechan.naju.domain.auth.dto.IssuedSession
import app.yechan.naju.domain.auth.entity.AdminSession
import app.yechan.naju.domain.auth.repository.AdminSessionRepository
import app.yechan.naju.global.security.AuthenticatedAdministrator
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Clock
import java.time.Duration
import java.util.UUID

@Service
class AdminSessions(
    private val sessions: AdminSessionRepository,
    private val tokens: SessionTokens,
    private val properties: AuthProperties,
    private val clock: Clock,
) {
    @Transactional
    fun open(administratorId: UUID): IssuedSession {
        val now = clock.instant()
        val token = tokens.issue(SessionTokens.ADMIN_PREFIX)
        val session =
            sessions.save(
                AdminSession(
                    administratorId = administratorId,
                    tokenHash = token.hash,
                    expiresAt = now.plus(properties.adminSession.absoluteTimeout),
                    lastUsedAt = now,
                ),
            )
        return IssuedSession(token.raw, session.expiresAt)
    }

    @Transactional
    fun authenticate(token: String): AuthenticatedAdministrator? {
        val session = sessions.findByTokenHash(tokens.hash(token)) ?: return null
        val now = clock.instant()
        if (!session.isActive(now, properties.adminSession.idleTimeout)) return null
        if (!session.lastUsedAt.plus(TOUCH_INTERVAL).isAfter(now)) session.touch(now)
        return AuthenticatedAdministrator(session.administratorId, session.id)
    }

    @Transactional
    fun close(sessionId: UUID) {
        sessions.deleteById(sessionId)
    }

    @Transactional
    fun deleteInactive(): Int {
        val now = clock.instant()
        return sessions.deleteInactive(now, now.minus(properties.adminSession.idleTimeout))
    }

    private companion object {
        val TOUCH_INTERVAL: Duration = Duration.ofMinutes(5)
    }
}
