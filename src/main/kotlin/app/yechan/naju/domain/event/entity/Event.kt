package app.yechan.naju.domain.event.entity

import app.yechan.naju.global.common.entity.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import jakarta.persistence.Version
import java.time.LocalDate
import java.util.UUID

@Entity
@Table(name = "event")
class Event(
    title: String,
    description: String,
    location: String?,
    startsOn: LocalDate,
    endsOn: LocalDate,
    imageId: UUID?,
    isVisible: Boolean,
) : BaseEntity() {
    @Column(nullable = false, length = 100)
    var title: String = title
        protected set

    @Column(nullable = false, length = 1000)
    var description: String = description
        protected set

    @Column(length = 200)
    var location: String? = location
        protected set

    @Column(nullable = false)
    var startsOn: LocalDate = startsOn
        protected set

    @Column(nullable = false)
    var endsOn: LocalDate = endsOn
        protected set

    var imageId: UUID? = imageId
        protected set

    @Column(nullable = false)
    var isVisible: Boolean = isVisible
        protected set

    @Version
    @Column(nullable = false)
    var revision: Long = 0
        protected set

    init {
        require(!endsOn.isBefore(startsOn)) { "Event must not end before it starts" }
    }

    fun update(
        title: String,
        description: String,
        location: String?,
        startsOn: LocalDate,
        endsOn: LocalDate,
        imageId: UUID?,
        isVisible: Boolean,
    ) {
        require(!endsOn.isBefore(startsOn)) { "Event must not end before it starts" }
        this.title = title
        this.description = description
        this.location = location
        this.startsOn = startsOn
        this.endsOn = endsOn
        this.imageId = imageId
        this.isVisible = isVisible
    }
}
