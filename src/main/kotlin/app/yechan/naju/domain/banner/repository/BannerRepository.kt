package app.yechan.naju.domain.banner.repository

import app.yechan.naju.domain.banner.entity.Banner
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import java.time.LocalDate
import java.util.UUID

interface BannerRepository : JpaRepository<Banner, UUID> {
    @Query(
        """
        select b from Banner b
        where b.isVisible = true
          and (b.startsOn is null or b.startsOn <= :today)
          and (b.endsOn is null or b.endsOn >= :today)
        order by b.position
        """,
    )
    fun findShownOn(today: LocalDate): List<Banner>

    fun findAllByOrderByPositionAsc(): List<Banner>

    @Query("select coalesce(max(b.position), -1) from Banner b")
    fun maxPosition(): Int

    @Modifying
    @Query("update Banner b set b.position = :position where b.id = :id")
    fun updatePosition(
        id: UUID,
        position: Int,
    ): Int

    @Query("select distinct b.imageId from Banner b where b.imageId in :ids")
    fun findImageIdsIn(ids: Collection<UUID>): List<UUID>
}
