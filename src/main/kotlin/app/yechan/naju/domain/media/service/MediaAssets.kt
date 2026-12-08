package app.yechan.naju.domain.media.service

import app.yechan.naju.domain.media.config.MediaProperties
import app.yechan.naju.domain.media.dto.AssetFile
import app.yechan.naju.domain.media.dto.AssetResponse
import app.yechan.naju.domain.media.dto.UploadedAsset
import app.yechan.naju.domain.media.entity.Asset
import app.yechan.naju.domain.media.exception.MediaErrorCode
import app.yechan.naju.domain.media.repository.AssetRepository
import app.yechan.naju.global.error.BusinessException
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.ObjectProvider
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.transaction.support.TransactionSynchronization
import org.springframework.transaction.support.TransactionSynchronizationManager
import java.security.MessageDigest
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.UUID

@Service
class MediaAssets(
    private val assets: AssetRepository,
    private val storage: AssetStorage,
    private val probe: ImageProbe,
    private val stripper: MetadataStripper,
    private val properties: MediaProperties,
    private val usages: ObjectProvider<AssetUsage>,
    private val clock: Clock,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    fun checkSize(size: Long) {
        if (size > properties.maxFileSize.toBytes()) throw BusinessException(MediaErrorCode.ASSET_TOO_LARGE)
    }

    @Transactional
    fun upload(original: ByteArray): UploadedAsset {
        if (original.isEmpty()) throw BusinessException(MediaErrorCode.ASSET_EMPTY)
        checkSize(original.size.toLong())
        val image = probe.inspect(original) ?: throw BusinessException(MediaErrorCode.ASSET_TYPE_NOT_ALLOWED)
        if (image.width !in 1..MAX_SIDE || image.height !in 1..MAX_SIDE ||
            image.width.toLong() * image.height > MAX_PIXELS
        ) {
            throw BusinessException(MediaErrorCode.ASSET_DIMENSIONS_INVALID)
        }
        val stripped =
            runCatching { stripper.strip(original, image.format) }.getOrNull()
                ?: throw BusinessException(MediaErrorCode.ASSET_TYPE_NOT_ALLOWED)
        val bytes = stripped.bytes

        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        assets.findBySha256(digest)?.let { return UploadedAsset(it.toResponse(), isCreated = false) }

        val folder = KEY_FOLDER.format(clock.instant().atOffset(ZoneOffset.UTC))
        val key = "assets/$folder/${UUID.randomUUID()}.${image.format.extension}"
        storage.put(key, bytes)
        try {
            val asset =
                assets.saveAndFlush(
                    Asset(
                        storageKey = key,
                        contentType = image.format.contentType,
                        byteSize = bytes.size.toLong(),
                        width = if (stripped.rotated) image.height else image.width,
                        height = if (stripped.rotated) image.width else image.height,
                        sha256 = digest,
                    ),
                )
            return UploadedAsset(asset.toResponse(), isCreated = true)
        } catch (ex: RuntimeException) {
            runCatching { storage.delete(key) }
            throw ex
        }
    }

    @Transactional(readOnly = true)
    fun get(id: UUID): AssetResponse = require(id).toResponse()

    @Transactional(readOnly = true)
    fun findAll(ids: Collection<UUID>): Map<UUID, AssetResponse> =
        if (ids.isEmpty()) emptyMap() else assets.findAllById(ids.toSet()).associate { it.id to it.toResponse() }

    @Transactional(readOnly = true)
    fun file(id: UUID): AssetFile {
        val asset = require(id)
        val resource = storage.read(asset.storageKey)
        if (!resource.exists()) {
            log.warn("Asset {} has no stored file", id)
            throw BusinessException(MediaErrorCode.ASSET_NOT_FOUND)
        }
        return AssetFile(resource, asset.contentType, asset.byteSize)
    }

    @Transactional
    fun deleteUnusedCreatedBefore(cutoff: Instant): Int {
        val candidates = assets.findAllByCreatedAtBefore(cutoff)
        if (candidates.isEmpty()) return 0
        val used =
            usages
                .orderedStream()
                .toList()
                .flatMap {
                    it.usedAmong(
                        candidates.map { asset ->
                            asset.id
                        },
                    )
                }.toSet()
        val targets = candidates.filterNot { it.id in used }
        assets.deleteAll(targets)
        deleteFilesAfterCommit(targets.map { it.storageKey })
        return targets.size
    }

    // Files go only once the row deletion is committed; a rollback must not leave a row without its file.
    private fun deleteFilesAfterCommit(keys: List<String>) {
        if (keys.isEmpty()) return
        TransactionSynchronizationManager.registerSynchronization(
            object : TransactionSynchronization {
                override fun afterCommit() {
                    keys.forEach { key ->
                        runCatching { storage.delete(key) }.onFailure { log.warn("Failed to delete file {}", key, it) }
                    }
                }
            },
        )
    }

    private fun require(id: UUID): Asset =
        assets.findById(id).orElse(null) ?: throw BusinessException(MediaErrorCode.ASSET_NOT_FOUND)

    private fun Asset.toResponse() =
        AssetResponse(
            id = id,
            url = "${properties.publicUrl}/api/v1/public/assets/$id",
            width = width,
            height = height,
        )

    private companion object {
        const val MAX_SIDE = 8_192
        const val MAX_PIXELS = 40_000_000L
        val KEY_FOLDER: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy/MM")
    }
}
