package app.yechan.naju.domain.user.controller

import app.yechan.naju.domain.media.service.MediaAssets
import app.yechan.naju.domain.user.dto.UpdateMeRequest
import app.yechan.naju.domain.user.dto.UserResponse
import app.yechan.naju.domain.user.service.Users
import app.yechan.naju.global.security.AuthenticatedUser
import jakarta.validation.Valid
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestPart
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.multipart.MultipartFile

@RestController
@RequestMapping("/api/v1/me")
class MeController(
    private val users: Users,
    private val media: MediaAssets,
) {
    @GetMapping
    fun get(
        @AuthenticationPrincipal user: AuthenticatedUser,
    ): UserResponse = users.get(user.id)

    @PatchMapping
    fun update(
        @AuthenticationPrincipal user: AuthenticatedUser,
        @Valid @RequestBody request: UpdateMeRequest,
    ): UserResponse = users.rename(user.id, checkNotNull(request.nickname))

    @DeleteMapping
    fun delete(
        @AuthenticationPrincipal user: AuthenticatedUser,
    ): ResponseEntity<Unit> {
        users.delete(user.id)
        return ResponseEntity.noContent().build()
    }

    @PutMapping("/profile-image", consumes = [MediaType.MULTIPART_FORM_DATA_VALUE])
    fun changeProfileImage(
        @AuthenticationPrincipal user: AuthenticatedUser,
        @RequestPart("file") file: MultipartFile,
    ): UserResponse {
        media.checkSize(file.size)
        return users.changeProfileImage(user.id, file.bytes)
    }

    @DeleteMapping("/profile-image")
    fun removeProfileImage(
        @AuthenticationPrincipal user: AuthenticatedUser,
    ): UserResponse = users.removeProfileImage(user.id)
}
