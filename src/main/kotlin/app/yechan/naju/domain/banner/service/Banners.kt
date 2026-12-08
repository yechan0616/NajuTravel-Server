package app.yechan.naju.domain.banner.service

import app.yechan.naju.domain.banner.dto.AdminBannerResponse
import app.yechan.naju.domain.banner.dto.BannerResponse
import app.yechan.naju.domain.banner.dto.SaveBannerRequest
import app.yechan.naju.domain.banner.entity.Banner
import app.yechan.naju.domain.banner.exception.BannerErrorCode
import app.yechan.naju.domain.banner.repository.BannerRepository
import app.yechan.naju.domain.media.dto.AssetResponse
import app.yechan.naju.domain.media.service.MediaAssets
import app.yechan.naju.global.common.request.requireRevision
import app.yechan.naju.global.error.BusinessException
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID

@Service
class Banners(
    private val banners: BannerRepository,
    private val media: MediaAssets,
    private val clock: Clock,
) {
    @Transactional(readOnly = true)
    fun shown(): List<BannerResponse> {
        val found = banners.findShownOn(LocalDate.now(clock.withZone(SEOUL)))
        val images = media.findAll(found.map { it.imageId })
        return found.mapNotNull { banner ->
            images[banner.imageId]?.let { BannerResponse(banner.id, banner.title, it, banner.linkUrl) }
        }
    }

    @Transactional(readOnly = true)
    fun list(): List<AdminBannerResponse> {
        val found = banners.findAllByOrderByPositionAsc()
        val images = media.findAll(found.map { it.imageId })
        return found.map { it.toAdminResponse(images) }
    }

    @Transactional(readOnly = true)
    fun get(id: UUID): AdminBannerResponse = require(id).toAdminResponse()

    @Transactional
    fun create(request: SaveBannerRequest): AdminBannerResponse {
        validate(request)
        val banner =
            banners.saveAndFlush(
                Banner(
                    title = request.title.trim(),
                    imageId = request.imageId,
                    linkUrl = request.linkUrl,
                    position = banners.maxPosition() + 1,
                    isVisible = request.isVisible,
                    startsOn = request.startsOn,
                    endsOn = request.endsOn,
                ),
            )
        return banner.toAdminResponse()
    }

    @Transactional
    fun update(
        id: UUID,
        request: SaveBannerRequest,
    ): AdminBannerResponse {
        val revision = requireRevision(request.revision)
        val banner = require(id)
        if (banner.revision != revision) throw BusinessException(BannerErrorCode.BANNER_REVISION_CONFLICT)
        validate(request)
        banner.update(
            request.title.trim(),
            request.imageId,
            request.linkUrl,
            request.isVisible,
            request.startsOn,
            request.endsOn,
        )
        return banners.saveAndFlush(banner).toAdminResponse()
    }

    @Transactional
    fun delete(id: UUID) {
        banners.delete(require(id))
    }

    @Transactional
    fun reorder(ids: List<UUID>) {
        val all = banners.findAll().map { it.id }.toSet()
        if (ids.size != all.size || ids.toSet() != all) throw BusinessException(BannerErrorCode.BANNER_ORDER_INVALID)
        ids.forEachIndexed { index, id -> banners.updatePosition(id, index) }
    }

    @Transactional(readOnly = true)
    fun imageIdsAmong(ids: Collection<UUID>): Set<UUID> =
        if (ids.isEmpty()) emptySet() else banners.findImageIdsIn(ids).toSet()

    private fun validate(request: SaveBannerRequest) {
        val startsOn = request.startsOn
        val endsOn = request.endsOn
        if (startsOn != null && endsOn != null && endsOn.isBefore(startsOn)) {
            throw BusinessException(BannerErrorCode.BANNER_PERIOD_INVALID)
        }
        media.get(request.imageId)
    }

    private fun require(id: UUID): Banner =
        banners.findById(id).orElse(null) ?: throw BusinessException(BannerErrorCode.BANNER_NOT_FOUND)

    private fun Banner.toAdminResponse(images: Map<UUID, AssetResponse>? = null) =
        AdminBannerResponse(
            id = id,
            title = title,
            image = images?.get(imageId) ?: media.get(imageId),
            linkUrl = linkUrl,
            position = position,
            isVisible = isVisible,
            startsOn = startsOn,
            endsOn = endsOn,
            revision = revision,
            createdAt = checkNotNull(createdAt),
            updatedAt = checkNotNull(updatedAt),
        )

    private companion object {
        val SEOUL: ZoneId = ZoneId.of("Asia/Seoul")
    }
}
