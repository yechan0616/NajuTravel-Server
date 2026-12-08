package app.yechan.naju.domain.event.repository

import app.yechan.naju.domain.event.entity.Event
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import java.time.LocalDate
import java.util.UUID

interface EventRepository : JpaRepository<Event, UUID> {
    @Query(
        """
        select e from Event e
        where e.isVisible = true and e.startsOn <= :to and e.endsOn >= :from
        order by e.startsOn, e.title
        """,
    )
    fun findVisibleOverlapping(
        from: LocalDate,
        to: LocalDate,
    ): List<Event>

    @Query("select e from Event e where e.startsOn <= :to and e.endsOn >= :from")
    fun findOverlapping(
        from: LocalDate,
        to: LocalDate,
        pageable: Pageable,
    ): Page<Event>

    @Query("select distinct e.imageId from Event e where e.imageId in :ids")
    fun findImageIdsIn(ids: Collection<UUID>): List<UUID>
}
