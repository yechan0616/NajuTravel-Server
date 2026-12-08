package app.yechan.naju.domain.banner.entity

import app.yechan.naju.global.common.entity.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import jakarta.persistence.Version
import java.time.LocalDate
import java.util.UUID

@Entity
@Table(name = "banner")
class Banner(
    title: String,
    imageId: UUID,
    linkUrl: String?,
    position: Int,
    isVisible: Boolean,
    startsOn: LocalDate?,
    endsOn: LocalDate?,
) : BaseEntity() {
    @Column(nullable = false, length = 60)
    var title: String = title
        protected set

    @Column(nullable = false)
    var imageId: UUID = imageId
        protected set

    @Column(length = 500)
    var linkUrl: String? = linkUrl
        protected set

    @Column(nullable = false)
    var position: Int = position
        protected set

    @Column(nullable = false)
    var isVisible: Boolean = isVisible
        protected set

    var startsOn: LocalDate? = startsOn
        protected set

    var endsOn: LocalDate? = endsOn
        protected set

    @Version
    @Column(nullable = false)
    var revision: Long = 0
        protected set

    fun update(
        title: String,
        imageId: UUID,
        linkUrl: String?,
        isVisible: Boolean,
        startsOn: LocalDate?,
        endsOn: LocalDate?,
    ) {
        this.title = title
        this.imageId = imageId
        this.linkUrl = linkUrl
        this.isVisible = isVisible
        this.startsOn = startsOn
        this.endsOn = endsOn
    }
}
