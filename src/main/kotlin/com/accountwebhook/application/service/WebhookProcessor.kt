package com.accountwebhook.application.service

import com.accountwebhook.adapter.out.persistence.WebhookEventStore
import com.accountwebhook.application.handler.HandlerRegistry
import com.accountwebhook.domain.model.WebhookEventType
import org.springframework.stereotype.Service

@Service
class WebhookProcessor(
    private val store: WebhookEventStore,
    private val registry: HandlerRegistry
) {
    fun persistReceived(eventId: String, type: WebhookEventType, payload: String) {
        store.persistReceived(eventId, type, payload)
    }

    /**
     * SQLite에서 lock 경합을 피하기 위해:
     * - claim + load는 store.claimAndLoad() 내부(짧은 @Transactional)
     * - 핸들러 실행은 트랜잭션 밖
     * - DONE/FAILED는 REQUIRES_NEW로 별도 커밋
     */
    fun claimAndProcess(eventId: String) {
        val event = store.claimAndLoad(eventId) ?: return

        try {
            val handler = registry.get(event.type)
            handler.handle(event)
            store.markDone(eventId)
        } catch (e: Exception) {
            store.markFailed(eventId, e.message ?: e::class.simpleName)
            throw e
        }
    }
}