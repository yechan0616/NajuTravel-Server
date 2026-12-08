package app.yechan.naju.domain.banner.dto

import app.yechan.naju.domain.media.dto.AssetResponse
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.Size
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class BannerResponse(
    val id: UUID,
    val title: String,
    val image: AssetResponse,
    val linkUrl: String?,
)

data class AdminBannerResponse(
    val id: UUID,
    val title: String,
    val image: AssetResponse,
    val linkUrl: String?,
    val position: Int,
    val isVisible: Boolean,
    val startsOn: LocalDate?,
    val endsOn: LocalDate?,
    val revision: Long,
    val createdAt: Instant,
    val updatedAt: Instant,
)

data class SaveBannerRequest(
    @field:NotBlank @field:Size(max = 60) val title: String,
    val imageId: UUID,
    @field:Size(max = 500)
    @field:Pattern(regexp = HTTPS_URL, message = "must be an https URL")
    val linkUrl: String? = null,
    val isVisible: Boolean = true,
    val startsOn: LocalDate? = null,
    val endsOn: LocalDate? = null,
    val revision: Long? = null,
)

// No whitespace or control characters anywhere, and a real host right after the scheme (blocks //host and /\host).
private const val HTTPS_URL = """^https://[^\s\p{Cntrl}/\\][^\s\p{Cntrl}]*$"""
