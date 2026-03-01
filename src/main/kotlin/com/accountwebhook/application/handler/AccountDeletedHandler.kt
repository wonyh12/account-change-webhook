package com.accountwebhook.application.handler

import com.accountwebhook.application.port.out.AccountCommandPort
import com.accountwebhook.domain.model.StoredWebhookEvent
import com.accountwebhook.domain.model.WebhookEventType
import com.fasterxml.jackson.databind.ObjectMapper
import org.springframework.stereotype.Component

@Component
class AccountDeletedHandler(
    private val objectMapper: ObjectMapper,
    private val accountPort: AccountCommandPort
) : EventTypeHandler {

    override val supportedTypes = setOf(WebhookEventType.ACCOUNT_DELETED)

    override fun handle(event: StoredWebhookEvent) {
        val node = objectMapper.readTree(event.payload)
        val accountId = node["accountId"]?.asText() ?: error("accountId missing")
        accountPort.deleteAccount(accountId)
    }
}