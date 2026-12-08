package app.yechan.naju.domain.event.controller

import app.yechan.naju.domain.event.dto.AdminEventResponse
import app.yechan.naju.domain.event.dto.EventResponse
import app.yechan.naju.domain.event.dto.SaveEventRequest
import app.yechan.naju.domain.event.service.Events
import app.yechan.naju.global.common.response.PageResponse
import jakarta.validation.Valid
import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.net.URI
import java.time.LocalDate
import java.util.UUID

@RestController
class EventController(
    private val events: Events,
) {
    @GetMapping("/api/v1/public/events")
    fun visible(
        @RequestParam from: LocalDate,
        @RequestParam to: LocalDate,
    ): List<EventResponse> = events.visible(from, to)
}

@RestController
@RequestMapping("/api/v1/admin/events")
class AdminEventController(
    private val events: Events,
) {
    @GetMapping
    fun list(
        @RequestParam(required = false) from: LocalDate?,
        @RequestParam(required = false) to: LocalDate?,
        @RequestParam(defaultValue = "0") @Min(0) page: Int,
        @RequestParam(defaultValue = "20") @Min(1) @Max(100) size: Int,
    ): PageResponse<AdminEventResponse> = events.list(from, to, page, size)

    @GetMapping("/{id}")
    fun get(
        @PathVariable id: UUID,
    ): AdminEventResponse = events.get(id)

    @PostMapping
    fun create(
        @Valid @RequestBody request: SaveEventRequest,
    ): ResponseEntity<AdminEventResponse> {
        val event = events.create(request)
        return ResponseEntity.created(URI.create("/api/v1/admin/events/${event.id}")).body(event)
    }

    @PutMapping("/{id}")
    fun update(
        @PathVariable id: UUID,
        @Valid @RequestBody request: SaveEventRequest,
    ): AdminEventResponse = events.update(id, request)

    @DeleteMapping("/{id}")
    fun delete(
        @PathVariable id: UUID,
    ): ResponseEntity<Unit> {
        events.delete(id)
        return ResponseEntity.noContent().build()
    }
}
