package app.yechan.naju.domain.auth.service

import app.yechan.naju.domain.auth.config.AuthProperties
import app.yechan.naju.domain.auth.dto.IssuedSession
import app.yechan.naju.domain.auth.entity.UserSession
import app.yechan.naju.domain.auth.repository.UserSessionRepository
import app.yechan.naju.global.security.AuthenticatedUser
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Clock
import java.time.Duration
import java.util.UUID

@Service
class UserSessions(
    private val sessions: UserSessionRepository,
    private val tokens: SessionTokens,
    private val properties: AuthProperties,
    private val clock: Clock,
) {
    @Transactional
    fun open(userId: UUID): IssuedSession {
        val now = clock.instant()
        val token = tokens.issue(SessionTokens.USER_PREFIX)
        val session =
            sessions.save(
                UserSession(
                    userId = userId,
                    tokenHash = token.hash,
                    expiresAt = now.plus(properties.userSession.absoluteTimeout),
                    lastUsedAt = now,
                ),
            )
        return IssuedSession(token.raw, session.expiresAt)
    }

    @Transactional
    fun authenticate(token: String): AuthenticatedUser? {
        val session = sessions.findByTokenHash(tokens.hash(token)) ?: return null
        val now = clock.instant()
        if (!session.isActive(now, properties.userSession.idleTimeout)) return null
        if (!session.lastUsedAt.plus(TOUCH_INTERVAL).isAfter(now)) session.touch(now)
        return AuthenticatedUser(session.userId, session.id)
    }

    @Transactional
    fun close(sessionId: UUID) {
        sessions.deleteById(sessionId)
    }

    @Transactional
    fun deleteInactive(): Int {
        val now = clock.instant()
        return sessions.deleteInactive(now, now.minus(properties.userSession.idleTimeout))
    }

    private companion object {
        val TOUCH_INTERVAL: Duration = Duration.ofMinutes(5)
    }
}
