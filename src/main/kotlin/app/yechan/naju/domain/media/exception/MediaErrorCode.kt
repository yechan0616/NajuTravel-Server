package app.yechan.naju.domain.media.exception

import app.yechan.naju.global.error.ErrorCode
import org.springframework.http.HttpStatus

enum class MediaErrorCode(
    override val status: HttpStatus,
    override val message: String,
) : ErrorCode {
    ASSET_NOT_FOUND(HttpStatus.NOT_FOUND, "Asset was not found."),
    ASSET_EMPTY(HttpStatus.BAD_REQUEST, "Uploaded file is empty."),
    ASSET_TOO_LARGE(HttpStatus.CONTENT_TOO_LARGE, "Uploaded file is too large."),
    ASSET_TYPE_NOT_ALLOWED(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Only JPEG, PNG and WebP images are allowed."),
    ASSET_DIMENSIONS_INVALID(HttpStatus.BAD_REQUEST, "Image dimensions are out of range."),
    ;

    override val code: String get() = name
}
