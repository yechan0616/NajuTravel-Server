package app.yechan.naju.domain.auth.entity

import app.yechan.naju.global.common.entity.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.time.Duration
import java.time.Instant

@Entity
@Table(name = "administrator")
class Administrator(
    @Column(nullable = false, updatable = false, length = 320)
    val email: String,
    passwordHash: String,
) : BaseEntity() {
    @Column(nullable = false)
    var passwordHash: String = passwordHash
        protected set

    @Column(nullable = false)
    var failedSignIns: Int = 0
        protected set

    var lockedUntil: Instant? = null
        protected set

    fun isLocked(now: Instant): Boolean = lockedUntil?.isAfter(now) == true

    fun recordFailedSignIn(
        now: Instant,
        maxAttempts: Int,
        lockFor: Duration,
    ) {
        failedSignIns += 1
        if (failedSignIns >= maxAttempts) {
            lockedUntil = now.plus(lockFor)
            failedSignIns = 0
        }
    }

    fun recordSignIn() {
        failedSignIns = 0
        lockedUntil = null
    }
}
