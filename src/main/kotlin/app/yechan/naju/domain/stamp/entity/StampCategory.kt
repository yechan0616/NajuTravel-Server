package app.yechan.naju.domain.stamp.entity

import app.yechan.naju.global.common.entity.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import jakarta.persistence.Version

@Entity
@Table(name = "stamp_category")
class StampCategory(
    slug: String,
    title: String,
    description: String,
    position: Int,
) : BaseEntity() {
    @Column(nullable = false, length = 40)
    var slug: String = slug
        protected set

    @Column(nullable = false, length = 60)
    var title: String = title
        protected set

    @Column(nullable = false, length = 500)
    var description: String = description
        protected set

    @Column(nullable = false)
    var position: Int = position
        protected set

    @Version
    @Column(nullable = false)
    var revision: Long = 0
        protected set

    fun update(
        slug: String,
        title: String,
        description: String,
    ) {
        this.slug = slug
        this.title = title
        this.description = description
    }
}
