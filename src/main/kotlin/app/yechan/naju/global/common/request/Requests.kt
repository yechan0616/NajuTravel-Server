package app.yechan.naju.global.common.request

import app.yechan.naju.global.error.BusinessException
import app.yechan.naju.global.error.CommonErrorCode
import app.yechan.naju.global.error.FieldViolation
import jakarta.validation.constraints.Size
import java.util.UUID

data class ReorderRequest(
    @field:Size(min = 1, max = 500) val ids: List<UUID>,
)

fun requireRevision(revision: Long?): Long =
    revision ?: throw BusinessException(
        CommonErrorCode.INVALID_INPUT,
        violations = listOf(FieldViolation("revision", "must not be null")),
    )
