package app.yechan.naju.domain.media.service

import java.util.UUID

fun interface AssetUsage {
    fun usedAmong(assetIds: Collection<UUID>): Set<UUID>
}
