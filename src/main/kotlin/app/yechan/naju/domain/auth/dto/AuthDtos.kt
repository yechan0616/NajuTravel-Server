package app.yechan.naju.domain.auth.dto

import app.yechan.naju.domain.user.dto.UserResponse
import jakarta.validation.Valid
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size
import java.time.Instant
import java.util.UUID

data class AppleSignInRequest(
    @field:NotBlank @field:Size(max = 8192) val identityToken: String,
    @field:NotBlank @field:Size(min = 16, max = 128) val rawNonce: String,
    @field:Valid val fullName: FullName? = null,
) {
    data class FullName(
        @field:Size(max = 50) val givenName: String? = null,
        @field:Size(max = 50) val familyName: String? = null,
    )
}

data class UserSessionResponse(
    val token: String,
    val expiresAt: Instant,
    val user: UserResponse,
    val isNewUser: Boolean,
)

data class AdminSignInRequest(
    @field:NotBlank @field:Size(max = 320) val email: String,
    @field:NotBlank @field:Size(max = 128) val password: String,
)

data class AdministratorResponse(
    val id: UUID,
    val email: String,
)

data class AdminSessionResponse(
    val token: String,
    val expiresAt: Instant,
    val administrator: AdministratorResponse,
)

class IssuedSession(
    val token: String,
    val expiresAt: Instant,
)

class AppleIdentity(
    val subject: String,
    val email: String?,
)
