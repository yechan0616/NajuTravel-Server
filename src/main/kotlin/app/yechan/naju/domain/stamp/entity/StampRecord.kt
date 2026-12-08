package app.yechan.naju.domain.stamp.entity

import app.yechan.naju.global.common.entity.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.FetchType
import jakarta.persistence.JoinColumn
import jakarta.persistence.ManyToOne
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

// Rows are inserted with a native upsert (StampRecordRepository.insertIfAbsent); the entity is for reads.
@Entity
@Table(name = "stamp_record")
class StampRecord(
    @Column(nullable = false, updatable = false)
    val userId: UUID,
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "stamp_id", nullable = false, updatable = false)
    val stamp: Stamp,
    @Column(nullable = false, updatable = false)
    val collectedAt: Instant,
) : BaseEntity()
