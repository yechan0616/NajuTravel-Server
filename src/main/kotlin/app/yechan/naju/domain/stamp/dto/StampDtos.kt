package app.yechan.naju.domain.stamp.dto

import app.yechan.naju.domain.media.dto.AssetResponse
import jakarta.validation.constraints.DecimalMax
import jakarta.validation.constraints.DecimalMin
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.Size
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

data class StampCategoryResponse(
    val slug: String,
    val title: String,
    val description: String,
    val stampCount: Long,
)

data class StampResponse(
    val id: UUID,
    val category: String,
    val name: String,
    val address: String,
    val description: String,
    val image: AssetResponse?,
    val latitude: BigDecimal?,
    val longitude: BigDecimal?,
)

data class MyStampResponse(
    val stamp: StampResponse,
    val collectedAt: Instant,
)

data class CollectedStampResponse(
    val stamp: StampResponse,
    val collectedAt: Instant,
    val isNew: Boolean,
)

data class StampSummaryResponse(
    val collected: Long,
    val total: Long,
    val byCategory: List<CategorySummary>,
) {
    data class CategorySummary(
        val slug: String,
        val collected: Long,
        val total: Long,
    )
}

data class CollectStampRequest(
    @field:NotBlank @field:Size(max = 64) val code: String,
)

data class AdminStampCategoryResponse(
    val id: UUID,
    val slug: String,
    val title: String,
    val description: String,
    val position: Int,
    val stampCount: Long,
    val revision: Long,
    val createdAt: Instant,
    val updatedAt: Instant,
)

data class SaveStampCategoryRequest(
    @field:NotBlank
    @field:Size(max = 40)
    @field:Pattern(regexp = "^[a-z0-9]+(-[a-z0-9]+)*$", message = "must be lowercase letters, digits and hyphens")
    val slug: String,
    @field:NotBlank @field:Size(max = 60) val title: String,
    @field:Size(max = 500) val description: String = "",
    val revision: Long? = null,
)

data class AdminStampResponse(
    val id: UUID,
    val categoryId: UUID,
    val category: String,
    val name: String,
    val address: String,
    val description: String,
    val image: AssetResponse?,
    val latitude: BigDecimal?,
    val longitude: BigDecimal?,
    val qrCode: String,
    val position: Int,
    val isVisible: Boolean,
    val collectorCount: Long,
    val revision: Long,
    val createdAt: Instant,
    val updatedAt: Instant,
)

data class SaveStampRequest(
    val categoryId: UUID,
    @field:NotBlank @field:Size(max = 60) val name: String,
    @field:NotBlank @field:Size(max = 200) val address: String,
    @field:Size(max = 1000) val description: String = "",
    val imageId: UUID? = null,
    @field:DecimalMin("-90") @field:DecimalMax("90") val latitude: BigDecimal? = null,
    @field:DecimalMin("-180") @field:DecimalMax("180") val longitude: BigDecimal? = null,
    val isVisible: Boolean = true,
    val revision: Long? = null,
)

data class StampOrderRequest(
    val categoryId: UUID,
    @field:Size(min = 1, max = 500) val ids: List<UUID>,
)
