package app.yechan.naju.domain.auth.repository

import app.yechan.naju.domain.auth.entity.AdminSession
import app.yechan.naju.domain.auth.entity.Administrator
import app.yechan.naju.domain.auth.entity.UserSession
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import java.time.Instant
import java.util.UUID

interface UserSessionRepository : JpaRepository<UserSession, UUID> {
    fun findByTokenHash(tokenHash: ByteArray): UserSession?

    @Modifying
    @Query("delete from UserSession s where s.expiresAt <= :now or s.lastUsedAt <= :idleCutoff")
    fun deleteInactive(
        now: Instant,
        idleCutoff: Instant,
    ): Int
}

interface AdminSessionRepository : JpaRepository<AdminSession, UUID> {
    fun findByTokenHash(tokenHash: ByteArray): AdminSession?

    @Modifying
    @Query("delete from AdminSession s where s.expiresAt <= :now or s.lastUsedAt <= :idleCutoff")
    fun deleteInactive(
        now: Instant,
        idleCutoff: Instant,
    ): Int
}

interface AdministratorRepository : JpaRepository<Administrator, UUID> {
    fun findByEmail(email: String): Administrator?
}
