package app.yechan.naju.domain.event.service

import app.yechan.naju.domain.media.service.AssetUsage
import org.springframework.stereotype.Component
import java.util.UUID

@Component
class EventAssetUsage(
    private val events: Events,
) : AssetUsage {
    override fun usedAmong(assetIds: Collection<UUID>): Set<UUID> = events.imageIdsAmong(assetIds)
}
