package app.yechan.naju.domain.stamp.controller

import app.yechan.naju.domain.stamp.dto.AdminStampCategoryResponse
import app.yechan.naju.domain.stamp.dto.AdminStampResponse
import app.yechan.naju.domain.stamp.dto.CollectStampRequest
import app.yechan.naju.domain.stamp.dto.CollectedStampResponse
import app.yechan.naju.domain.stamp.dto.MyStampResponse
import app.yechan.naju.domain.stamp.dto.SaveStampCategoryRequest
import app.yechan.naju.domain.stamp.dto.SaveStampRequest
import app.yechan.naju.domain.stamp.dto.StampCategoryResponse
import app.yechan.naju.domain.stamp.dto.StampOrderRequest
import app.yechan.naju.domain.stamp.dto.StampResponse
import app.yechan.naju.domain.stamp.dto.StampSummaryResponse
import app.yechan.naju.domain.stamp.service.StampCategories
import app.yechan.naju.domain.stamp.service.StampCollection
import app.yechan.naju.domain.stamp.service.Stamps
import app.yechan.naju.global.common.request.ReorderRequest
import app.yechan.naju.global.common.response.PageResponse
import app.yechan.naju.global.security.AuthenticatedUser
import jakarta.validation.Valid
import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
import jakarta.validation.constraints.Size
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.core.annotation.AuthenticationPrincipal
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
import java.util.UUID

@RestController
@RequestMapping("/api/v1/public")
class StampController(
    private val categories: StampCategories,
    private val stamps: Stamps,
) {
    @GetMapping("/stamp-categories")
    fun categories(): List<StampCategoryResponse> = categories.visible()

    @GetMapping("/stamps")
    fun stamps(
        @RequestParam(required = false) @Size(max = 40) category: String?,
    ): List<StampResponse> = stamps.visible(category)
}

@RestController
@RequestMapping("/api/v1/me/stamps")
class MyStampController(
    private val collection: StampCollection,
) {
    @GetMapping
    fun mine(
        @AuthenticationPrincipal user: AuthenticatedUser,
    ): List<MyStampResponse> = collection.mine(user.id)

    @GetMapping("/summary")
    fun summary(
        @AuthenticationPrincipal user: AuthenticatedUser,
    ): StampSummaryResponse = collection.summary(user.id)

    @PostMapping
    fun collect(
        @AuthenticationPrincipal user: AuthenticatedUser,
        @Valid @RequestBody request: CollectStampRequest,
    ): ResponseEntity<CollectedStampResponse> {
        val collected = collection.collect(user.id, request.code)
        return ResponseEntity.status(if (collected.isNew) HttpStatus.CREATED else HttpStatus.OK).body(collected)
    }
}

@RestController
@RequestMapping("/api/v1/admin/stamp-categories")
class AdminStampCategoryController(
    private val categories: StampCategories,
) {
    @GetMapping
    fun list(): List<AdminStampCategoryResponse> = categories.list()

    @GetMapping("/{id}")
    fun get(
        @PathVariable id: UUID,
    ): AdminStampCategoryResponse = categories.get(id)

    @PostMapping
    fun create(
        @Valid @RequestBody request: SaveStampCategoryRequest,
    ): ResponseEntity<AdminStampCategoryResponse> {
        val category = categories.create(request)
        return ResponseEntity.created(URI.create("/api/v1/admin/stamp-categories/${category.id}")).body(category)
    }

    @PutMapping("/{id}")
    fun update(
        @PathVariable id: UUID,
        @Valid @RequestBody request: SaveStampCategoryRequest,
    ): AdminStampCategoryResponse = categories.update(id, request)

    @DeleteMapping("/{id}")
    fun delete(
        @PathVariable id: UUID,
    ): ResponseEntity<Unit> {
        categories.delete(id)
        return ResponseEntity.noContent().build()
    }

    @PutMapping("/order")
    fun reorder(
        @Valid @RequestBody request: ReorderRequest,
    ): ResponseEntity<Unit> {
        categories.reorder(request.ids)
        return ResponseEntity.noContent().build()
    }
}

@RestController
@RequestMapping("/api/v1/admin/stamps")
class AdminStampController(
    private val stamps: Stamps,
) {
    @GetMapping
    fun list(
        @RequestParam(required = false) categoryId: UUID?,
        @RequestParam(defaultValue = "0") @Min(0) page: Int,
        @RequestParam(defaultValue = "20") @Min(1) @Max(100) size: Int,
    ): PageResponse<AdminStampResponse> = stamps.list(categoryId, page, size)

    @GetMapping("/{id}")
    fun get(
        @PathVariable id: UUID,
    ): AdminStampResponse = stamps.get(id)

    @PostMapping
    fun create(
        @Valid @RequestBody request: SaveStampRequest,
    ): ResponseEntity<AdminStampResponse> {
        val stamp = stamps.create(request)
        return ResponseEntity.created(URI.create("/api/v1/admin/stamps/${stamp.id}")).body(stamp)
    }

    @PutMapping("/{id}")
    fun update(
        @PathVariable id: UUID,
        @Valid @RequestBody request: SaveStampRequest,
    ): AdminStampResponse = stamps.update(id, request)

    @PostMapping("/{id}/qr-code")
    fun reissueQrCode(
        @PathVariable id: UUID,
    ): AdminStampResponse = stamps.reissueQrCode(id)

    @DeleteMapping("/{id}")
    fun delete(
        @PathVariable id: UUID,
    ): ResponseEntity<Unit> {
        stamps.delete(id)
        return ResponseEntity.noContent().build()
    }

    @PutMapping("/order")
    fun reorder(
        @Valid @RequestBody request: StampOrderRequest,
    ): ResponseEntity<Unit> {
        stamps.reorder(request)
        return ResponseEntity.noContent().build()
    }
}
