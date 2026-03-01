package com.accountwebhook.adapter.out.persistence

import com.accountwebhook.domain.model.StoredWebhookEvent
import com.accountwebhook.domain.model.WebhookEventStatus
import com.accountwebhook.domain.model.WebhookEventType
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Propagation
import org.springframework.transaction.annotation.Transactional

@Component
class WebhookEventStore(
    private val repo: WebhookEventRepository
) {
    fun findByEventId(eventId: String): WebhookEventEntity? =
        repo.findByEventId(eventId)

    /**
     * 저장 없이 처리 금지:
     * - 이미 존재하면 덮어쓰지 않고 그대로 반환
     * - 동시에 들어와도 unique + 예외 처리로 1개만 남김
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    fun persistReceived(eventId: String, type: WebhookEventType, payload: String): WebhookEventEntity {
        repo.findByEventId(eventId)?.let { return it }

        return try {
            repo.saveAndFlush(
                WebhookEventEntity(
                    eventId = eventId,
                    eventType = type.name,
                    status = WebhookEventStatus.RECEIVED,
                    payload = payload
                )
            )
        } catch (e: DataIntegrityViolationException) {
            repo.findByEventId(eventId) ?: throw e
        }
    }

    /**
     * SQLite lock 경합 방지용:
     * - claim(UPDATE) + 조회를 "짧은 트랜잭션"에서 끝내고 커밋
     * - 그 다음 핸들러 처리는 트랜잭션 밖에서 수행
     */
    @Transactional
    fun claimAndLoad(eventId: String): StoredWebhookEvent? {
        val entity = repo.findByEventId(eventId) ?: return null

        // 이미 처리 완료/처리 중이면 재처리 금지
        if (entity.status == WebhookEventStatus.DONE || entity.status == WebhookEventStatus.PROCESSING) {
            return null
        }

        // RECEIVED/FAILED만 PROCESSING으로 원자적으로 claim
        if (repo.claim(eventId) != 1) return null

        // DB 기준 최신 상태를 다시 읽어서 반환
        val claimed = repo.findByEventId(eventId) ?: return null
        val type = WebhookEventType.valueOf(claimed.eventType)

        return StoredWebhookEvent(
            eventId = claimed.eventId,
            type = type,
            payload = claimed.payload
        )
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    fun markDone(eventId: String) {
        repo.mark(eventId, "DONE", null)
        repo.flush()
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    fun markFailed(eventId: String, error: String?) {
        repo.mark(eventId, "FAILED", error)
        repo.flush()
    }
}