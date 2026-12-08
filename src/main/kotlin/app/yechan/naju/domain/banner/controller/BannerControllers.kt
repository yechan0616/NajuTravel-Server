package app.yechan.naju.domain.banner.controller

import app.yechan.naju.domain.banner.dto.AdminBannerResponse
import app.yechan.naju.domain.banner.dto.BannerResponse
import app.yechan.naju.domain.banner.dto.SaveBannerRequest
import app.yechan.naju.domain.banner.service.Banners
import app.yechan.naju.global.common.request.ReorderRequest
import jakarta.validation.Valid
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.net.URI
import java.util.UUID

@RestController
class BannerController(
    private val banners: Banners,
) {
    @GetMapping("/api/v1/public/banners")
    fun shown(): List<BannerResponse> = banners.shown()
}

@RestController
@RequestMapping("/api/v1/admin/banners")
class AdminBannerController(
    private val banners: Banners,
) {
    @GetMapping
    fun list(): List<AdminBannerResponse> = banners.list()

    @GetMapping("/{id}")
    fun get(
        @PathVariable id: UUID,
    ): AdminBannerResponse = banners.get(id)

    @PostMapping
    fun create(
        @Valid @RequestBody request: SaveBannerRequest,
    ): ResponseEntity<AdminBannerResponse> {
        val banner = banners.create(request)
        return ResponseEntity.created(URI.create("/api/v1/admin/banners/${banner.id}")).body(banner)
    }

    @PutMapping("/{id}")
    fun update(
        @PathVariable id: UUID,
        @Valid @RequestBody request: SaveBannerRequest,
    ): AdminBannerResponse = banners.update(id, request)

    @DeleteMapping("/{id}")
    fun delete(
        @PathVariable id: UUID,
    ): ResponseEntity<Unit> {
        banners.delete(id)
        return ResponseEntity.noContent().build()
    }

    @PutMapping("/order")
    fun reorder(
        @Valid @RequestBody request: ReorderRequest,
    ): ResponseEntity<Unit> {
        banners.reorder(request.ids)
        return ResponseEntity.noContent().build()
    }
}
