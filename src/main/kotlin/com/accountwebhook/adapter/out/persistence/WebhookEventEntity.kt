package com.accountwebhook.adapter.out.persistence

import com.accountwebhook.domain.model.WebhookEventStatus
import jakarta.persistence.*
import org.hibernate.annotations.CreationTimestamp
import org.hibernate.annotations.UpdateTimestamp
import java.time.LocalDateTime

@Entity
@Table(
    name = "webhook_event",
    uniqueConstraints = [
        UniqueConstraint(
            name = "ux_webhook_event_event_id",
            columnNames = ["event_id"]
        )
    ]
)
class WebhookEventEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null,

    @Column(name = "event_id", nullable = false, length = 128)
    var eventId: String,

    @Column(name = "event_type", nullable = false, length = 64)
    var eventType: String,

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 16)
    var status: WebhookEventStatus,

    @Column(name = "payload", nullable = false, columnDefinition = "TEXT")
    var payload: String,

    @Column(name = "attempt_count", nullable = false)
    var attemptCount: Int = 0,

    @Column(name = "last_error", columnDefinition = "TEXT")
    var lastError: String? = null,

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    var createdAt: LocalDateTime? = null,

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    var updatedAt: LocalDateTime? = null
)