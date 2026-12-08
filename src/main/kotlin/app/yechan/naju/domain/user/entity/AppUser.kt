package app.yechan.naju.domain.user.entity

import app.yechan.naju.global.common.entity.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.util.UUID

@Entity
@Table(name = "app_user")
class AppUser(
    @Column(nullable = false, updatable = false)
    val appleUserId: String,
    email: String?,
    nickname: Nickname,
) : BaseEntity() {
    @Column(length = 320)
    var email: String? = email
        protected set

    @Column(nullable = false, length = Nickname.MAX_LENGTH)
    var nickname: String = nickname.value
        protected set

    var profileImageId: UUID? = null
        protected set

    fun rename(nickname: Nickname) {
        this.nickname = nickname.value
    }

    fun changeProfileImage(imageId: UUID?) {
        profileImageId = imageId
    }

    fun recordEmail(email: String?) {
        if (email != null) this.email = email
    }
}

@JvmInline
value class Nickname private constructor(
    val value: String,
) {
    companion object {
        const val MAX_LENGTH = 20

        fun parse(raw: String): Nickname? {
            val trimmed = raw.trim()
            if (trimmed.isEmpty() || trimmed.length > MAX_LENGTH) return null
            if (trimmed.any { it.isISOControl() }) return null
            return Nickname(trimmed)
        }
    }
}
