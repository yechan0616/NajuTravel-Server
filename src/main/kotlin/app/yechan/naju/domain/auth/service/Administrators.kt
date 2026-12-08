package app.yechan.naju.domain.auth.service

import app.yechan.naju.domain.auth.dto.AdminSessionResponse
import app.yechan.naju.domain.auth.dto.AdministratorResponse
import app.yechan.naju.domain.auth.entity.Administrator
import app.yechan.naju.domain.auth.exception.AuthErrorCode
import app.yechan.naju.domain.auth.repository.AdministratorRepository
import app.yechan.naju.global.error.BusinessException
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Clock
import java.time.Duration
import java.util.UUID

@Service
class Administrators(
    private val administrators: AdministratorRepository,
    private val sessions: AdminSessions,
    private val passwordEncoder: PasswordEncoder,
    private val clock: Clock,
) {
    private val dummyHash: String by lazy { checkNotNull(passwordEncoder.encode("timing-equalizer-password")) }

    // Failed attempts and locks must be saved even though the call ends with an exception.
    @Transactional(noRollbackFor = [BusinessException::class])
    fun signIn(
        email: String,
        password: String,
    ): AdminSessionResponse {
        val administrator = administrators.findByEmail(normalize(email))
        if (administrator == null) {
            passwordEncoder.matches(password, dummyHash)
            throw BusinessException(AuthErrorCode.AUTH_SIGN_IN_FAILED)
        }
        val now = clock.instant()
        val matches = passwordEncoder.matches(password, administrator.passwordHash)
        if (administrator.isLocked(now)) throw BusinessException(AuthErrorCode.AUTH_SIGN_IN_FAILED)
        if (!matches) {
            administrator.recordFailedSignIn(now, MAX_ATTEMPTS, LOCK_DURATION)
            throw BusinessException(AuthErrorCode.AUTH_SIGN_IN_FAILED)
        }
        administrator.recordSignIn()
        val session = sessions.open(administrator.id)
        return AdminSessionResponse(session.token, session.expiresAt, administrator.toResponse())
    }

    @Transactional
    fun createIfNone(
        email: String,
        password: String,
    ): Boolean {
        require(password.length in PASSWORD_LENGTH) { "Administrator password must be $PASSWORD_LENGTH characters" }
        val normalized = normalize(email)
        require(normalized.indexOf('@') > 0) { "Administrator email is invalid" }
        if (administrators.count() > 0) return false
        administrators.save(Administrator(normalized, checkNotNull(passwordEncoder.encode(password))))
        return true
    }

    @Transactional(readOnly = true)
    fun get(id: UUID): AdministratorResponse =
        administrators.findById(id).orElse(null)?.toResponse()
            ?: throw BusinessException(AuthErrorCode.AUTH_SIGN_IN_FAILED)

    private fun normalize(email: String): String = email.trim().lowercase()

    private fun Administrator.toResponse() = AdministratorResponse(id, email)

    private companion object {
        const val MAX_ATTEMPTS = 5
        val LOCK_DURATION: Duration = Duration.ofMinutes(15)
        val PASSWORD_LENGTH = 12..128
    }
}
