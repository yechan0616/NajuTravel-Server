package app.yechan.naju.domain.stamp.service

import app.yechan.naju.domain.media.service.AssetUsage
import org.springframework.stereotype.Component
import java.util.UUID

@Component
class StampAssetUsage(
    private val stamps: Stamps,
) : AssetUsage {
    override fun usedAmong(assetIds: Collection<UUID>): Set<UUID> = stamps.imageIdsAmong(assetIds)
}
