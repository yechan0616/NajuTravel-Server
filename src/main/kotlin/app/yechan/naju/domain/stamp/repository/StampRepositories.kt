package app.yechan.naju.domain.stamp.repository

import app.yechan.naju.domain.stamp.entity.Stamp
import app.yechan.naju.domain.stamp.entity.StampCategory
import app.yechan.naju.domain.stamp.entity.StampRecord
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import java.time.Instant
import java.util.UUID

interface CategoryCount {
    val categoryId: UUID
    val count: Long
}

interface StampCount {
    val stampId: UUID
    val count: Long
}

interface StampCategoryRepository : JpaRepository<StampCategory, UUID> {
    fun findAllByOrderByPositionAsc(): List<StampCategory>

    fun findBySlug(slug: String): StampCategory?

    fun existsBySlugAndIdNot(
        slug: String,
        id: UUID,
    ): Boolean

    fun existsBySlug(slug: String): Boolean

    @Query("select coalesce(max(c.position), -1) from StampCategory c")
    fun maxPosition(): Int

    @Modifying
    @Query("update StampCategory c set c.position = :position where c.id = :id")
    fun updatePosition(
        id: UUID,
        position: Int,
    ): Int
}

interface StampRepository : JpaRepository<Stamp, UUID> {
    @Query(
        """
        select s from Stamp s join fetch s.category c
        where s.isVisible = true
        order by c.position, s.position, s.name
        """,
    )
    fun findAllVisible(): List<Stamp>

    @Query(
        """
        select s from Stamp s join fetch s.category c
        where s.isVisible = true and c.id = :categoryId
        order by s.position, s.name
        """,
    )
    fun findVisibleByCategoryId(categoryId: UUID): List<Stamp>

    @Query("select s from Stamp s join fetch s.category where s.isVisible = true and s.qrCode = :qrCode")
    fun findVisibleByQrCode(qrCode: String): Stamp?

    @Query(
        value = "select s from Stamp s join fetch s.category c order by c.position, s.position, s.name",
        countQuery = "select count(s) from Stamp s",
    )
    fun findAllOrdered(pageable: Pageable): Page<Stamp>

    @Query(
        value = "select s from Stamp s join fetch s.category c where c.id = :categoryId order by s.position, s.name",
        countQuery = "select count(s) from Stamp s where s.category.id = :categoryId",
    )
    fun findAllByCategoryOrdered(
        categoryId: UUID,
        pageable: Pageable,
    ): Page<Stamp>

    fun findAllByCategoryId(categoryId: UUID): List<Stamp>

    fun existsByCategoryId(categoryId: UUID): Boolean

    fun existsByQrCode(qrCode: String): Boolean

    @Query(
        "select s.category.id as categoryId, count(s) as count from Stamp s where s.isVisible = true group by s.category.id",
    )
    fun countVisibleByCategory(): List<CategoryCount>

    @Query("select s.category.id as categoryId, count(s) as count from Stamp s group by s.category.id")
    fun countAllByCategory(): List<CategoryCount>

    @Query("select coalesce(max(s.position), -1) from Stamp s where s.category.id = :categoryId")
    fun maxPosition(categoryId: UUID): Int

    @Modifying
    @Query("update Stamp s set s.position = :position where s.id = :id")
    fun updatePosition(
        id: UUID,
        position: Int,
    ): Int

    @Query("select distinct s.imageId from Stamp s where s.imageId in :ids")
    fun findImageIdsIn(ids: Collection<UUID>): List<UUID>
}

interface StampRecordRepository : JpaRepository<StampRecord, UUID> {
    @Modifying
    @Query(
        value = """
        insert into stamp_record (id, user_id, stamp_id, collected_at, created_at, updated_at)
        values (:id, :userId, :stampId, :now, :now, :now)
        on conflict (user_id, stamp_id) do nothing
        """,
        nativeQuery = true,
    )
    fun insertIfAbsent(
        id: UUID,
        userId: UUID,
        stampId: UUID,
        now: Instant,
    ): Int

    @Query(
        "select r from StampRecord r join fetch r.stamp s join fetch s.category where r.userId = :userId and s.id = :stampId",
    )
    fun findByUserIdAndStampId(
        userId: UUID,
        stampId: UUID,
    ): StampRecord?

    @Query(
        """
        select r from StampRecord r join fetch r.stamp s join fetch s.category
        where r.userId = :userId
        order by r.collectedAt desc
        """,
    )
    fun findAllByUserId(userId: UUID): List<StampRecord>

    @Query(
        """
        select s.category.id as categoryId, count(r) as count from StampRecord r join r.stamp s
        where r.userId = :userId and s.isVisible = true
        group by s.category.id
        """,
    )
    fun countVisibleByCategory(userId: UUID): List<CategoryCount>

    @Query(
        "select r.stamp.id as stampId, count(r) as count from StampRecord r where r.stamp.id in :stampIds group by r.stamp.id",
    )
    fun countByStampIds(stampIds: Collection<UUID>): List<StampCount>

    fun existsByStampId(stampId: UUID): Boolean
}
