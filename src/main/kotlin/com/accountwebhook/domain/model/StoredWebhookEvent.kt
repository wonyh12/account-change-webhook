package com.accountwebhook.domain.model

data class StoredWebhookEvent(
    val eventId: String,
    val type: WebhookEventType,
    val payload: String
)