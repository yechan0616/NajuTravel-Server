package app.yechan.naju.domain.stamp.service

import app.yechan.naju.domain.stamp.dto.CollectedStampResponse
import app.yechan.naju.domain.stamp.dto.MyStampResponse
import app.yechan.naju.domain.stamp.dto.StampSummaryResponse
import app.yechan.naju.domain.stamp.exception.StampErrorCode
import app.yechan.naju.domain.stamp.repository.StampCategoryRepository
import app.yechan.naju.domain.stamp.repository.StampRecordRepository
import app.yechan.naju.domain.stamp.repository.StampRepository
import app.yechan.naju.global.error.BusinessException
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Clock
import java.util.UUID

@Service
class StampCollection(
    private val stamps: StampRepository,
    private val records: StampRecordRepository,
    private val categories: StampCategoryRepository,
    private val views: StampViews,
    private val clock: Clock,
) {
    @Transactional
    fun collect(
        userId: UUID,
        code: String,
    ): CollectedStampResponse {
        if (!QrCodeGenerator.FORMAT.matches(code)) throw BusinessException(StampErrorCode.STAMP_NOT_FOUND)
        val stamp = stamps.findVisibleByQrCode(code) ?: throw BusinessException(StampErrorCode.STAMP_NOT_FOUND)
        val isNew = records.insertIfAbsent(UUID.randomUUID(), userId, stamp.id, clock.instant()) == 1
        val record = checkNotNull(records.findByUserIdAndStampId(userId, stamp.id))
        return CollectedStampResponse(views.toResponse(stamp), record.collectedAt, isNew)
    }

    @Transactional(readOnly = true)
    fun mine(userId: UUID): List<MyStampResponse> {
        val found = records.findAllByUserId(userId)
        val images = views.images(found.map { it.stamp })
        return found.map { MyStampResponse(views.toResponse(it.stamp, images), it.collectedAt) }
    }

    @Transactional(readOnly = true)
    fun summary(userId: UUID): StampSummaryResponse {
        val totals = stamps.countVisibleByCategory().associate { it.categoryId to it.count }
        val collected = records.countVisibleByCategory(userId).associate { it.categoryId to it.count }
        val byCategory =
            categories.findAllByOrderByPositionAsc().map {
                StampSummaryResponse.CategorySummary(it.slug, collected[it.id] ?: 0, totals[it.id] ?: 0)
            }
        return StampSummaryResponse(byCategory.sumOf { it.collected }, byCategory.sumOf { it.total }, byCategory)
    }
}
