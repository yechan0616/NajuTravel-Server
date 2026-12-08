package app.yechan.naju.domain.user.service

import app.yechan.naju.domain.media.service.MediaAssets
import app.yechan.naju.domain.user.dto.SignUpResult
import app.yechan.naju.domain.user.dto.UserResponse
import app.yechan.naju.domain.user.entity.AppUser
import app.yechan.naju.domain.user.entity.Nickname
import app.yechan.naju.domain.user.exception.UserErrorCode
import app.yechan.naju.domain.user.repository.AppUserRepository
import app.yechan.naju.global.error.BusinessException
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.security.SecureRandom
import java.util.UUID

@Service
class Users(
    private val users: AppUserRepository,
    private val media: MediaAssets,
) {
    private val random = SecureRandom()

    @Transactional
    fun signUpOrFind(
        appleUserId: String,
        email: String?,
        suggestedNickname: String?,
    ): SignUpResult {
        users.findByAppleUserId(appleUserId)?.let { existing ->
            existing.recordEmail(email)
            return SignUpResult(existing.toResponse(), isNew = false)
        }
        val nickname = suggestedNickname?.let { Nickname.parse(it.take(Nickname.MAX_LENGTH)) } ?: defaultNickname()
        val user = users.saveAndFlush(AppUser(appleUserId = appleUserId, email = email, nickname = nickname))
        return SignUpResult(user.toResponse(), isNew = true)
    }

    @Transactional(readOnly = true)
    fun get(id: UUID): UserResponse = require(id).toResponse()

    @Transactional
    fun rename(
        id: UUID,
        nickname: String,
    ): UserResponse {
        val user = require(id)
        user.rename(Nickname.parse(nickname) ?: throw BusinessException(UserErrorCode.USER_NICKNAME_INVALID))
        return user.toResponse()
    }

    @Transactional
    fun changeProfileImage(
        id: UUID,
        bytes: ByteArray,
    ): UserResponse {
        val user = require(id)
        user.changeProfileImage(media.upload(bytes).asset.id)
        return user.toResponse()
    }

    @Transactional
    fun removeProfileImage(id: UUID): UserResponse {
        val user = require(id)
        user.changeProfileImage(null)
        return user.toResponse()
    }

    // Sessions and stamp records go with the row (on delete cascade); the old image is left to media cleanup.
    @Transactional
    fun delete(id: UUID) {
        users.delete(require(id))
    }

    @Transactional(readOnly = true)
    fun profileImageIdsAmong(ids: Collection<UUID>): Set<UUID> =
        if (ids.isEmpty()) emptySet() else users.findProfileImageIdsIn(ids).toSet()

    private fun defaultNickname(): Nickname = checkNotNull(Nickname.parse("나주 여행자 %04d".format(random.nextInt(10_000))))

    private fun require(id: UUID): AppUser =
        users.findById(id).orElse(null) ?: throw BusinessException(UserErrorCode.USER_NOT_FOUND)

    private fun AppUser.toResponse() =
        UserResponse(
            id = id,
            nickname = nickname,
            email = email,
            profileImage = profileImageId?.let { media.get(it) },
            createdAt = checkNotNull(createdAt),
        )
}
