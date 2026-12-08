package app.yechan.naju.domain.banner.exception

import app.yechan.naju.global.error.ErrorCode
import org.springframework.http.HttpStatus

enum class BannerErrorCode(
    override val status: HttpStatus,
    override val message: String,
) : ErrorCode {
    BANNER_NOT_FOUND(HttpStatus.NOT_FOUND, "Banner was not found."),
    BANNER_PERIOD_INVALID(HttpStatus.BAD_REQUEST, "Banner must not end before it starts."),
    BANNER_ORDER_INVALID(HttpStatus.BAD_REQUEST, "Order must list every banner exactly once."),
    BANNER_REVISION_CONFLICT(HttpStatus.CONFLICT, "Banner was modified by someone else."),
    ;

    override val code: String get() = name
}
