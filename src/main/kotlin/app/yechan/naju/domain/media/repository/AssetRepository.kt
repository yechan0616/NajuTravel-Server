package app.yechan.naju.domain.media.repository

import app.yechan.naju.domain.media.entity.Asset
import org.springframework.data.jpa.repository.JpaRepository
import java.time.Instant
import java.util.UUID

interface AssetRepository : JpaRepository<Asset, UUID> {
    fun findBySha256(sha256: ByteArray): Asset?

    fun findAllByCreatedAtBefore(cutoff: Instant): List<Asset>
}
