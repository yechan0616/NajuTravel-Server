package app.yechan.naju.domain.event.exception

import app.yechan.naju.global.error.ErrorCode
import org.springframework.http.HttpStatus

enum class EventErrorCode(
    override val status: HttpStatus,
    override val message: String,
) : ErrorCode {
    EVENT_NOT_FOUND(HttpStatus.NOT_FOUND, "Event was not found."),
    EVENT_PERIOD_INVALID(HttpStatus.BAD_REQUEST, "Event must not end before it starts."),
    EVENT_RANGE_INVALID(HttpStatus.BAD_REQUEST, "Query range must not end before it starts."),
    EVENT_RANGE_TOO_LONG(HttpStatus.BAD_REQUEST, "Query range must be at most 62 days."),
    EVENT_REVISION_CONFLICT(HttpStatus.CONFLICT, "Event was modified by someone else."),
    ;

    override val code: String get() = name
}
