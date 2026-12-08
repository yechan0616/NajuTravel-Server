package app.yechan.naju.domain.event.dto

import app.yechan.naju.domain.media.dto.AssetResponse
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class EventResponse(
    val id: UUID,
    val title: String,
    val description: String,
    val location: String?,
    val startsOn: LocalDate,
    val endsOn: LocalDate,
    val image: AssetResponse?,
)

data class AdminEventResponse(
    val id: UUID,
    val title: String,
    val description: String,
    val location: String?,
    val startsOn: LocalDate,
    val endsOn: LocalDate,
    val image: AssetResponse?,
    val isVisible: Boolean,
    val revision: Long,
    val createdAt: Instant,
    val updatedAt: Instant,
)

data class SaveEventRequest(
    @field:NotBlank @field:Size(max = 100) val title: String,
    @field:Size(max = 1000) val description: String = "",
    @field:Size(max = 200) val location: String? = null,
    val startsOn: LocalDate,
    val endsOn: LocalDate,
    val imageId: UUID? = null,
    val isVisible: Boolean = true,
    val revision: Long? = null,
)
