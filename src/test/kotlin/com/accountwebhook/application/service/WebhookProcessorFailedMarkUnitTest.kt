package com.accountwebhook.application.service

import com.accountwebhook.adapter.out.persistence.WebhookEventStore
import com.accountwebhook.application.handler.EventTypeHandler
import com.accountwebhook.application.handler.HandlerRegistry
import com.accountwebhook.domain.model.StoredWebhookEvent
import com.accountwebhook.domain.model.WebhookEventType
import io.mockk.*
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class WebhookProcessorFailedMarkUnitTest {

    private val store = mockk<WebhookEventStore>(relaxed = true)

    @Test
    fun `when handler throws, processor should mark FAILED`() {
        // given
        val eventId = "evt-1"
        val stored = StoredWebhookEvent(
            eventId = eventId,
            type = WebhookEventType.ACCOUNT_DELETED,
            payload = """{"accountId":"acc-1"}"""
        )

        // 기존 claim() 대신 claimAndLoad()를 mock
        every { store.claimAndLoad(eventId) } returns stored

        // handler 준비: 예외 던지기
        val handler = mockk<EventTypeHandler>()
        every { handler.supportedTypes } returns setOf(WebhookEventType.ACCOUNT_DELETED)
        every { handler.handle(stored) } throws RuntimeException("boom")

        val registry = HandlerRegistry(listOf(handler))
        val processor = WebhookProcessor(store, registry)

        // when + then
        assertThrows<RuntimeException> {
            processor.claimAndProcess(eventId)
        }

        // 실패 기록은 반드시 호출되어야 함
        verify(exactly = 1) {
            store.markFailed(eventId, match { it.contains("boom") })
        }

        // 성공 처리 호출은 없어야 함
        verify(exactly = 0) { store.markDone(any()) }
    }

    @Test
    fun `when claimAndLoad returns null, processor should do nothing`() {
        val eventId = "evt-2"

        every { store.claimAndLoad(eventId) } returns null

        val handler = mockk<EventTypeHandler>(relaxed = true)
        every { handler.supportedTypes } returns setOf(WebhookEventType.ACCOUNT_DELETED)

        val registry = HandlerRegistry(listOf(handler))
        val processor = WebhookProcessor(store, registry)

        processor.claimAndProcess(eventId)

        verify(exactly = 0) { store.markDone(any()) }
        verify(exactly = 0) { store.markFailed(any(), any()) }
        verify(exactly = 0) { handler.handle(any()) }
    }
}