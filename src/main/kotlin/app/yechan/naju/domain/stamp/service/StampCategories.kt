package app.yechan.naju.domain.stamp.service

import app.yechan.naju.domain.stamp.dto.AdminStampCategoryResponse
import app.yechan.naju.domain.stamp.dto.SaveStampCategoryRequest
import app.yechan.naju.domain.stamp.dto.StampCategoryResponse
import app.yechan.naju.domain.stamp.entity.StampCategory
import app.yechan.naju.domain.stamp.exception.StampErrorCode
import app.yechan.naju.domain.stamp.repository.StampCategoryRepository
import app.yechan.naju.domain.stamp.repository.StampRepository
import app.yechan.naju.global.common.request.requireRevision
import app.yechan.naju.global.error.BusinessException
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

@Service
class StampCategories(
    private val categories: StampCategoryRepository,
    private val stamps: StampRepository,
) {
    @Transactional(readOnly = true)
    fun visible(): List<StampCategoryResponse> {
        val counts = stamps.countVisibleByCategory().associate { it.categoryId to it.count }
        return categories.findAllByOrderByPositionAsc().map {
            StampCategoryResponse(it.slug, it.title, it.description, counts[it.id] ?: 0)
        }
    }

    @Transactional(readOnly = true)
    fun list(): List<AdminStampCategoryResponse> {
        val counts = stamps.countAllByCategory().associate { it.categoryId to it.count }
        return categories.findAllByOrderByPositionAsc().map { it.toAdminResponse(counts[it.id] ?: 0) }
    }

    @Transactional(readOnly = true)
    fun get(id: UUID): AdminStampCategoryResponse = require(id).toAdminResponse()

    @Transactional
    fun create(request: SaveStampCategoryRequest): AdminStampCategoryResponse {
        if (categories.existsBySlug(request.slug)) throw BusinessException(StampErrorCode.STAMP_CATEGORY_SLUG_TAKEN)
        val category =
            categories.saveAndFlush(
                StampCategory(
                    slug = request.slug,
                    title = request.title.trim(),
                    description = request.description.trim(),
                    position = categories.maxPosition() + 1,
                ),
            )
        return category.toAdminResponse(0)
    }

    @Transactional
    fun update(
        id: UUID,
        request: SaveStampCategoryRequest,
    ): AdminStampCategoryResponse {
        val revision = requireRevision(request.revision)
        val category = require(id)
        if (category.revision != revision) throw BusinessException(StampErrorCode.STAMP_CATEGORY_REVISION_CONFLICT)
        if (categories.existsBySlugAndIdNot(
                request.slug,
                id,
            )
        ) {
            throw BusinessException(StampErrorCode.STAMP_CATEGORY_SLUG_TAKEN)
        }
        category.update(request.slug, request.title.trim(), request.description.trim())
        return categories.saveAndFlush(category).toAdminResponse()
    }

    @Transactional
    fun delete(id: UUID) {
        val category = require(id)
        if (stamps.existsByCategoryId(id)) throw BusinessException(StampErrorCode.STAMP_CATEGORY_IN_USE)
        categories.delete(category)
    }

    @Transactional
    fun reorder(ids: List<UUID>) {
        val all = categories.findAll().map { it.id }.toSet()
        if (ids.size != all.size || ids.toSet() != all) throw BusinessException(StampErrorCode.STAMP_ORDER_INVALID)
        ids.forEachIndexed { index, id -> categories.updatePosition(id, index) }
    }

    @Transactional(readOnly = true)
    fun requireBySlug(slug: String): StampCategory =
        categories.findBySlug(slug) ?: throw BusinessException(StampErrorCode.STAMP_CATEGORY_NOT_FOUND)

    @Transactional(readOnly = true)
    fun require(id: UUID): StampCategory =
        categories.findById(id).orElse(null) ?: throw BusinessException(StampErrorCode.STAMP_CATEGORY_NOT_FOUND)

    private fun StampCategory.toAdminResponse(stampCount: Long = stamps.findAllByCategoryId(id).size.toLong()) =
        AdminStampCategoryResponse(
            id = id,
            slug = slug,
            title = title,
            description = description,
            position = position,
            stampCount = stampCount,
            revision = revision,
            createdAt = checkNotNull(createdAt),
            updatedAt = checkNotNull(updatedAt),
        )
}
