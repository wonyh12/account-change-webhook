package com.accountwebhook.application.handler

import com.accountwebhook.application.port.out.AccountCommandPort
import com.accountwebhook.domain.model.StoredWebhookEvent
import com.accountwebhook.domain.model.WebhookEventType
import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.api.Test

class AccountDeletedHandlerTest {
    private val om = jacksonObjectMapper()
    private val port = mockk<AccountCommandPort>(relaxed = true)
    private val handler = AccountDeletedHandler(om, port)

    @Test
    fun `should parse payload and call delete`() {
        val payload = """{"accountId":"acc-9"}"""
        val event = StoredWebhookEvent("evt-9", WebhookEventType.ACCOUNT_DELETED, payload)

        handler.handle(event)

        verify(exactly = 1) { port.deleteAccount("acc-9") }
    }
}