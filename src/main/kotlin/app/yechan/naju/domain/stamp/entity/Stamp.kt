package app.yechan.naju.domain.stamp.entity

import app.yechan.naju.global.common.entity.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.FetchType
import jakarta.persistence.JoinColumn
import jakarta.persistence.ManyToOne
import jakarta.persistence.Table
import jakarta.persistence.Version
import java.math.BigDecimal
import java.util.UUID

@Entity
@Table(name = "stamp")
class Stamp(
    category: StampCategory,
    name: String,
    address: String,
    description: String,
    imageId: UUID?,
    location: GeoPoint?,
    qrCode: String,
    position: Int,
    isVisible: Boolean,
) : BaseEntity() {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    var category: StampCategory = category
        protected set

    @Column(nullable = false, length = 60)
    var name: String = name
        protected set

    @Column(nullable = false, length = 200)
    var address: String = address
        protected set

    @Column(nullable = false, length = 1000)
    var description: String = description
        protected set

    var imageId: UUID? = imageId
        protected set

    @Column(precision = 9, scale = 6)
    var latitude: BigDecimal? = location?.latitude
        protected set

    @Column(precision = 9, scale = 6)
    var longitude: BigDecimal? = location?.longitude
        protected set

    @Column(nullable = false, length = 22)
    var qrCode: String = qrCode
        protected set

    @Column(nullable = false)
    var position: Int = position
        protected set

    @Column(nullable = false)
    var isVisible: Boolean = isVisible
        protected set

    @Version
    @Column(nullable = false)
    var revision: Long = 0
        protected set

    val location: GeoPoint?
        get() {
            val lat = latitude ?: return null
            val lng = longitude ?: return null
            return GeoPoint(lat, lng)
        }

    fun update(
        name: String,
        address: String,
        description: String,
        imageId: UUID?,
        location: GeoPoint?,
        isVisible: Boolean,
    ) {
        this.name = name
        this.address = address
        this.description = description
        this.imageId = imageId
        this.latitude = location?.latitude
        this.longitude = location?.longitude
        this.isVisible = isVisible
    }

    fun moveTo(
        category: StampCategory,
        position: Int,
    ) {
        this.category = category
        this.position = position
    }

    fun reissueQrCode(qrCode: String) {
        this.qrCode = qrCode
    }
}

data class GeoPoint(
    val latitude: BigDecimal,
    val longitude: BigDecimal,
) {
    init {
        require(
            latitude.abs() <= BigDecimal(90) && longitude.abs() <= BigDecimal(180),
        ) { "Coordinates are out of range" }
    }
}
