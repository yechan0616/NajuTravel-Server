package app.yechan.naju.domain.stamp.exception

import app.yechan.naju.global.error.ErrorCode
import org.springframework.http.HttpStatus

enum class StampErrorCode(
    override val status: HttpStatus,
    override val message: String,
) : ErrorCode {
    STAMP_NOT_FOUND(HttpStatus.NOT_FOUND, "Stamp was not found."),
    STAMP_IN_USE(HttpStatus.CONFLICT, "Stamp has been collected and cannot be deleted."),
    STAMP_REVISION_CONFLICT(HttpStatus.CONFLICT, "Stamp was modified by someone else."),
    STAMP_LOCATION_INVALID(HttpStatus.BAD_REQUEST, "Latitude and longitude must be given together."),
    STAMP_ORDER_INVALID(HttpStatus.BAD_REQUEST, "Order must list every item exactly once."),
    STAMP_CATEGORY_NOT_FOUND(HttpStatus.NOT_FOUND, "Stamp category was not found."),
    STAMP_CATEGORY_SLUG_TAKEN(HttpStatus.CONFLICT, "Stamp category slug is already used."),
    STAMP_CATEGORY_IN_USE(HttpStatus.CONFLICT, "Stamp category still has stamps."),
    STAMP_CATEGORY_REVISION_CONFLICT(HttpStatus.CONFLICT, "Stamp category was modified by someone else."),
    ;

    override val code: String get() = name
}
