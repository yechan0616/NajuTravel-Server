package app.yechan.naju.domain.media.entity

import app.yechan.naju.global.common.entity.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table

@Entity
@Table(name = "asset")
class Asset(
    @Column(nullable = false, updatable = false, length = 100)
    val storageKey: String,
    @Column(nullable = false, updatable = false, length = 20)
    val contentType: String,
    @Column(nullable = false, updatable = false)
    val byteSize: Long,
    @Column(nullable = false, updatable = false)
    val width: Int,
    @Column(nullable = false, updatable = false)
    val height: Int,
    @Column(nullable = false, updatable = false)
    val sha256: ByteArray,
) : BaseEntity()
