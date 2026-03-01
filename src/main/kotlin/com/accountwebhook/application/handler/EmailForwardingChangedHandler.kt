package com.accountwebhook.application.handler

import com.accountwebhook.application.port.out.AccountCommandPort
import com.accountwebhook.domain.model.StoredWebhookEvent
import com.accountwebhook.domain.model.WebhookEventType
import com.fasterxml.jackson.databind.ObjectMapper
import org.springframework.stereotype.Component

@Component
class EmailForwardingChangedHandler(
    private val objectMapper: ObjectMapper,
    private val accountPort: AccountCommandPort
) : EventTypeHandler {

    override val supportedTypes = setOf(WebhookEventType.EMAIL_FORWARDING_CHANGED)

    override fun handle(event: StoredWebhookEvent) {
        val node = objectMapper.readTree(event.payload)
        val accountId = node["accountId"]?.asText() ?: error("accountId missing")
        val enabled = node["enabled"]?.asBoolean() ?: error("enabled missing")
        accountPort.updateEmailForwarding(accountId, enabled)
    }
}