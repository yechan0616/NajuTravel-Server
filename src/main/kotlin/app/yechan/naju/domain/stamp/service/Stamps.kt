package app.yechan.naju.domain.stamp.service

import app.yechan.naju.domain.media.dto.AssetResponse
import app.yechan.naju.domain.media.service.MediaAssets
import app.yechan.naju.domain.stamp.dto.AdminStampResponse
import app.yechan.naju.domain.stamp.dto.SaveStampRequest
import app.yechan.naju.domain.stamp.dto.StampOrderRequest
import app.yechan.naju.domain.stamp.dto.StampResponse
import app.yechan.naju.domain.stamp.entity.GeoPoint
import app.yechan.naju.domain.stamp.entity.Stamp
import app.yechan.naju.domain.stamp.exception.StampErrorCode
import app.yechan.naju.domain.stamp.repository.StampRecordRepository
import app.yechan.naju.domain.stamp.repository.StampRepository
import app.yechan.naju.global.common.request.requireRevision
import app.yechan.naju.global.common.response.PageResponse
import app.yechan.naju.global.error.BusinessException
import org.springframework.data.domain.PageRequest
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

@Service
class Stamps(
    private val stamps: StampRepository,
    private val records: StampRecordRepository,
    private val categories: StampCategories,
    private val qrCodes: QrCodeGenerator,
    private val views: StampViews,
    private val media: MediaAssets,
) {
    @Transactional(readOnly = true)
    fun visible(categorySlug: String?): List<StampResponse> {
        val found =
            if (categorySlug == null) {
                stamps.findAllVisible()
            } else {
                stamps.findVisibleByCategoryId(categories.requireBySlug(categorySlug).id)
            }
        return views.toResponses(found)
    }

    @Transactional(readOnly = true)
    fun list(
        categoryId: UUID?,
        page: Int,
        size: Int,
    ): PageResponse<AdminStampResponse> {
        val pageable = PageRequest.of(page, size)
        val found =
            if (categoryId ==
                null
            ) {
                stamps.findAllOrdered(pageable)
            } else {
                stamps.findAllByCategoryOrdered(categoryId, pageable)
            }
        val images = views.images(found.content)
        val collectors = collectorCounts(found.content.map { it.id })
        return PageResponse.of(found) { it.toAdminResponse(images, collectors[it.id] ?: 0) }
    }

    @Transactional(readOnly = true)
    fun get(id: UUID): AdminStampResponse = require(id).toAdminResponse()

    @Transactional
    fun create(request: SaveStampRequest): AdminStampResponse {
        val location = validate(request)
        val category = categories.require(request.categoryId)
        val stamp =
            stamps.saveAndFlush(
                Stamp(
                    category = category,
                    name = request.name.trim(),
                    address = request.address.trim(),
                    description = request.description.trim(),
                    imageId = request.imageId,
                    location = location,
                    qrCode = newQrCode(),
                    position = stamps.maxPosition(category.id) + 1,
                    isVisible = request.isVisible,
                ),
            )
        return stamp.toAdminResponse()
    }

    @Transactional
    fun update(
        id: UUID,
        request: SaveStampRequest,
    ): AdminStampResponse {
        val revision = requireRevision(request.revision)
        val stamp = require(id)
        if (stamp.revision != revision) throw BusinessException(StampErrorCode.STAMP_REVISION_CONFLICT)
        val location = validate(request)
        if (stamp.category.id != request.categoryId) {
            val category = categories.require(request.categoryId)
            stamp.moveTo(category, stamps.maxPosition(category.id) + 1)
        }
        stamp.update(
            name = request.name.trim(),
            address = request.address.trim(),
            description = request.description.trim(),
            imageId = request.imageId,
            location = location,
            isVisible = request.isVisible,
        )
        return stamps.saveAndFlush(stamp).toAdminResponse()
    }

    @Transactional
    fun reissueQrCode(id: UUID): AdminStampResponse {
        val stamp = require(id)
        stamp.reissueQrCode(newQrCode())
        return stamps.saveAndFlush(stamp).toAdminResponse()
    }

    @Transactional
    fun delete(id: UUID) {
        val stamp = require(id)
        if (records.existsByStampId(id)) throw BusinessException(StampErrorCode.STAMP_IN_USE)
        stamps.delete(stamp)
    }

    @Transactional
    fun reorder(request: StampOrderRequest) {
        val all = stamps.findAllByCategoryId(categories.require(request.categoryId).id).map { it.id }.toSet()
        if (request.ids.size != all.size ||
            request.ids.toSet() != all
        ) {
            throw BusinessException(StampErrorCode.STAMP_ORDER_INVALID)
        }
        request.ids.forEachIndexed { index, id -> stamps.updatePosition(id, index) }
    }

    @Transactional(readOnly = true)
    fun imageIdsAmong(ids: Collection<UUID>): Set<UUID> =
        if (ids.isEmpty()) emptySet() else stamps.findImageIdsIn(ids).toSet()

    private fun validate(request: SaveStampRequest): GeoPoint? {
        if ((request.latitude == null) !=
            (request.longitude == null)
        ) {
            throw BusinessException(StampErrorCode.STAMP_LOCATION_INVALID)
        }
        request.imageId?.let { media.get(it) }
        val latitude = request.latitude ?: return null
        val longitude = request.longitude ?: return null
        return GeoPoint(latitude, longitude)
    }

    private fun newQrCode(): String =
        generateSequence { qrCodes.generate() }.take(MAX_QR_ATTEMPTS).firstOrNull { !stamps.existsByQrCode(it) }
            ?: error("Could not generate a unique QR code")

    private fun collectorCounts(ids: Collection<UUID>): Map<UUID, Long> =
        if (ids.isEmpty()) emptyMap() else records.countByStampIds(ids).associate { it.stampId to it.count }

    private fun require(id: UUID): Stamp =
        stamps.findById(id).orElse(null) ?: throw BusinessException(StampErrorCode.STAMP_NOT_FOUND)

    private fun Stamp.toAdminResponse(
        images: Map<UUID, AssetResponse> = views.images(listOf(this)),
        collectorCount: Long = collectorCounts(listOf(id))[id] ?: 0,
    ) = AdminStampResponse(
        id = id,
        categoryId = category.id,
        category = category.slug,
        name = name,
        address = address,
        description = description,
        image = imageId?.let { images[it] },
        latitude = latitude,
        longitude = longitude,
        qrCode = qrCode,
        position = position,
        isVisible = isVisible,
        collectorCount = collectorCount,
        revision = revision,
        createdAt = checkNotNull(createdAt),
        updatedAt = checkNotNull(updatedAt),
    )

    private companion object {
        const val MAX_QR_ATTEMPTS = 5
    }
}
