package com.accountwebhook.application.handler

import com.accountwebhook.domain.model.StoredWebhookEvent
import com.accountwebhook.domain.model.WebhookEventType

interface EventTypeHandler {
    val supportedTypes: Set<WebhookEventType>
    fun handle(event: StoredWebhookEvent)
}