package app.yechan.naju.domain.stamp.service

import app.yechan.naju.domain.media.dto.AssetResponse
import app.yechan.naju.domain.media.service.MediaAssets
import app.yechan.naju.domain.stamp.dto.StampResponse
import app.yechan.naju.domain.stamp.entity.Stamp
import org.springframework.stereotype.Component
import java.util.UUID

@Component
class StampViews(
    private val media: MediaAssets,
) {
    fun images(stamps: Collection<Stamp>): Map<UUID, AssetResponse> = media.findAll(stamps.mapNotNull { it.imageId })

    fun toResponse(
        stamp: Stamp,
        images: Map<UUID, AssetResponse> = images(listOf(stamp)),
    ) = StampResponse(
        id = stamp.id,
        category = stamp.category.slug,
        name = stamp.name,
        address = stamp.address,
        description = stamp.description,
        image = stamp.imageId?.let { images[it] },
        latitude = stamp.latitude,
        longitude = stamp.longitude,
    )

    fun toResponses(stamps: List<Stamp>): List<StampResponse> {
        val images = images(stamps)
        return stamps.map { toResponse(it, images) }
    }
}
