package com.accountwebhook.application.handler

import com.accountwebhook.application.port.out.AccountCommandPort
import com.accountwebhook.domain.model.StoredWebhookEvent
import com.accountwebhook.domain.model.WebhookEventType
import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.api.Test

class EmailForwardingChangedHandlerTest {

    private val om = jacksonObjectMapper()
    private val port = mockk<AccountCommandPort>(relaxed = true)
    private val handler = EmailForwardingChangedHandler(om, port)

    @Test
    fun `should parse payload and call port`() {
        val payload = """{"accountId":"acc-1","enabled":true}"""
        val event = StoredWebhookEvent("evt-1", WebhookEventType.EMAIL_FORWARDING_CHANGED, payload)

        handler.handle(event)

        verify(exactly = 1) { port.updateEmailForwarding("acc-1", true) }
    }
}