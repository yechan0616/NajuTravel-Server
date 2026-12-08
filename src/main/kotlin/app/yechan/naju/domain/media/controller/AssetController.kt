package app.yechan.naju.domain.media.controller

import app.yechan.naju.domain.media.dto.AssetResponse
import app.yechan.naju.domain.media.service.MediaAssets
import org.springframework.core.io.Resource
import org.springframework.http.CacheControl
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestPart
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.multipart.MultipartFile
import java.net.URI
import java.time.Duration
import java.util.UUID

@RestController
class AssetController(
    private val assets: MediaAssets,
) {
    @PostMapping("/api/v1/admin/assets", consumes = [MediaType.MULTIPART_FORM_DATA_VALUE])
    fun upload(
        @RequestPart("file") file: MultipartFile,
    ): ResponseEntity<AssetResponse> {
        assets.checkSize(file.size)
        val uploaded = assets.upload(file.bytes)
        if (!uploaded.isCreated) return ResponseEntity.ok(uploaded.asset)
        return ResponseEntity.created(URI.create(uploaded.asset.url)).body(uploaded.asset)
    }

    @GetMapping("/api/v1/public/assets/{id}")
    fun file(
        @PathVariable id: UUID,
    ): ResponseEntity<Resource> {
        val file = assets.file(id)
        return ResponseEntity
            .ok()
            .contentType(MediaType.parseMediaType(file.contentType))
            .contentLength(file.byteSize)
            .cacheControl(CacheControl.maxAge(Duration.ofDays(365)).cachePublic().immutable())
            .header("X-Content-Type-Options", "nosniff")
            .body(file.resource)
    }
}
