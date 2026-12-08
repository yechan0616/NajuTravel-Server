package app.yechan.naju.domain.banner.service

import app.yechan.naju.domain.media.service.AssetUsage
import org.springframework.stereotype.Component
import java.util.UUID

@Component
class BannerAssetUsage(
    private val banners: Banners,
) : AssetUsage {
    override fun usedAmong(assetIds: Collection<UUID>): Set<UUID> = banners.imageIdsAmong(assetIds)
}
