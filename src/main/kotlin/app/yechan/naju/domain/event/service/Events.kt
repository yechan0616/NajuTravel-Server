package app.yechan.naju.domain.event.service

import app.yechan.naju.domain.event.dto.AdminEventResponse
import app.yechan.naju.domain.event.dto.EventResponse
import app.yechan.naju.domain.event.dto.SaveEventRequest
import app.yechan.naju.domain.event.entity.Event
import app.yechan.naju.domain.event.exception.EventErrorCode
import app.yechan.naju.domain.event.repository.EventRepository
import app.yechan.naju.domain.media.dto.AssetResponse
import app.yechan.naju.domain.media.service.MediaAssets
import app.yechan.naju.global.common.response.PageResponse
import app.yechan.naju.global.error.BusinessException
import app.yechan.naju.global.error.CommonErrorCode
import app.yechan.naju.global.error.FieldViolation
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Sort
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.UUID

@Service
class Events(
    private val events: EventRepository,
    private val media: MediaAssets,
) {
    @Transactional(readOnly = true)
    fun visible(
        from: LocalDate,
        to: LocalDate,
    ): List<EventResponse> {
        if (to.isBefore(from)) throw BusinessException(EventErrorCode.EVENT_RANGE_INVALID)
        if (ChronoUnit.DAYS.between(from, to) >
            MAX_RANGE_DAYS
        ) {
            throw BusinessException(EventErrorCode.EVENT_RANGE_TOO_LONG)
        }
        val found = events.findVisibleOverlapping(from, to)
        val images = media.findAll(found.mapNotNull { it.imageId })
        return found.map { it.toResponse(images) }
    }

    @Transactional(readOnly = true)
    fun list(
        from: LocalDate?,
        to: LocalDate?,
        page: Int,
        size: Int,
    ): PageResponse<AdminEventResponse> {
        val found = events.findOverlapping(from ?: EARLIEST, to ?: LATEST, PageRequest.of(page, size, ADMIN_ORDER))
        val images = media.findAll(found.content.mapNotNull { it.imageId })
        return PageResponse.of(found) { it.toAdminResponse(images) }
    }

    @Transactional(readOnly = true)
    fun get(id: UUID): AdminEventResponse = require(id).toAdminResponse()

    @Transactional
    fun create(request: SaveEventRequest): AdminEventResponse {
        validate(request)
        val event =
            events.saveAndFlush(
                Event(
                    title = request.title.trim(),
                    description = request.description.trim(),
                    location = request.location.normalized(),
                    startsOn = request.startsOn,
                    endsOn = request.endsOn,
                    imageId = request.imageId,
                    isVisible = request.isVisible,
                ),
            )
        return event.toAdminResponse()
    }

    @Transactional
    fun update(
        id: UUID,
        request: SaveEventRequest,
    ): AdminEventResponse {
        val revision =
            request.revision
                ?: throw BusinessException(
                    CommonErrorCode.INVALID_INPUT,
                    violations = listOf(FieldViolation("revision", "must not be null")),
                )
        val event = require(id)
        if (event.revision != revision) throw BusinessException(EventErrorCode.EVENT_REVISION_CONFLICT)
        validate(request)
        event.update(
            title = request.title.trim(),
            description = request.description.trim(),
            location = request.location.normalized(),
            startsOn = request.startsOn,
            endsOn = request.endsOn,
            imageId = request.imageId,
            isVisible = request.isVisible,
        )
        return events.saveAndFlush(event).toAdminResponse()
    }

    @Transactional
    fun delete(id: UUID) {
        events.delete(require(id))
    }

    @Transactional(readOnly = true)
    fun imageIdsAmong(ids: Collection<UUID>): Set<UUID> =
        if (ids.isEmpty()) emptySet() else events.findImageIdsIn(ids).toSet()

    private fun validate(request: SaveEventRequest) {
        if (request.endsOn.isBefore(request.startsOn)) throw BusinessException(EventErrorCode.EVENT_PERIOD_INVALID)
        request.imageId?.let { media.get(it) }
    }

    private fun require(id: UUID): Event =
        events.findById(id).orElse(null) ?: throw BusinessException(EventErrorCode.EVENT_NOT_FOUND)

    private fun String?.normalized(): String? = this?.trim()?.ifEmpty { null }

    private fun Event.image(images: Map<UUID, AssetResponse>?): AssetResponse? =
        imageId?.let { id -> if (images != null) images[id] else media.get(id) }

    private fun Event.toResponse(images: Map<UUID, AssetResponse>) =
        EventResponse(id, title, description, location, startsOn, endsOn, image(images))

    private fun Event.toAdminResponse(images: Map<UUID, AssetResponse>? = null) =
        AdminEventResponse(
            id = id,
            title = title,
            description = description,
            location = location,
            startsOn = startsOn,
            endsOn = endsOn,
            image = image(images),
            isVisible = isVisible,
            revision = revision,
            createdAt = checkNotNull(createdAt),
            updatedAt = checkNotNull(updatedAt),
        )

    private companion object {
        const val MAX_RANGE_DAYS = 62L
        val EARLIEST: LocalDate = LocalDate.of(1, 1, 1)
        val LATEST: LocalDate = LocalDate.of(9999, 12, 31)
        val ADMIN_ORDER: Sort = Sort.by(Sort.Order.desc("startsOn"), Sort.Order.asc("title"))
    }
}
