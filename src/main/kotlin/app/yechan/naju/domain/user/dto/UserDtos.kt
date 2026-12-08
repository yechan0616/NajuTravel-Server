package app.yechan.naju.domain.user.dto

import app.yechan.naju.domain.media.dto.AssetResponse
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Size
import java.time.Instant
import java.util.UUID

data class UserResponse(
    val id: UUID,
    val nickname: String,
    val email: String?,
    val profileImage: AssetResponse?,
    val createdAt: Instant,
)

class SignUpResult(
    val user: UserResponse,
    val isNew: Boolean,
)

data class UpdateMeRequest(
    @field:NotNull @field:Size(max = 40) val nickname: String?,
)
