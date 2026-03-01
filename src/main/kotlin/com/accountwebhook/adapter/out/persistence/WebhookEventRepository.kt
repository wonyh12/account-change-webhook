package com.accountwebhook.adapter.out.persistence

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.transaction.annotation.Transactional

interface WebhookEventRepository : JpaRepository<WebhookEventEntity, Long> {

    fun findByEventId(eventId: String): WebhookEventEntity?

    @Transactional
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(
        value = """
            UPDATE webhook_event
               SET status = 'PROCESSING',
                   updated_at = CURRENT_TIMESTAMP
             WHERE event_id = :eventId
               AND status IN ('RECEIVED','FAILED')
        """,
        nativeQuery = true
    )
    fun claim(@Param("eventId") eventId: String): Int

    @Transactional
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(
        value = """
            UPDATE webhook_event
               SET status = :status,
                   last_error = :lastError,
                   attempt_count = attempt_count + 1,
                   updated_at = CURRENT_TIMESTAMP
             WHERE event_id = :eventId
        """,
        nativeQuery = true
    )
    fun mark(
        @Param("eventId") eventId: String,
        @Param("status") status: String,
        @Param("lastError") lastError: String?
    ): Int
}