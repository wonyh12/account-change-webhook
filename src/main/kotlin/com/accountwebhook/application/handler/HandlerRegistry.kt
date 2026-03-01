package com.accountwebhook.application.handler

import com.accountwebhook.domain.model.WebhookEventType
import org.springframework.stereotype.Component

@Component
class HandlerRegistry(handlers: List<EventTypeHandler>) {

    private val handlerMap: Map<WebhookEventType, EventTypeHandler> =
        handlers
            .flatMap { h -> h.supportedTypes.map { t -> t to h } }
            .groupBy({ it.first }, { it.second })
            .also { grouped ->
                grouped.forEach { (type, hs) ->
                    require(hs.size == 1) { "Duplicate handlers for type=$type: ${hs.map { it::class.qualifiedName }}" }
                }
            }
            .mapValues { it.value.single() }

    fun get(type: WebhookEventType): EventTypeHandler =
        handlerMap[type] ?: throw IllegalArgumentException("No handler registered for type=$type")
}