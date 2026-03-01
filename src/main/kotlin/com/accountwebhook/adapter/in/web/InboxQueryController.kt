package com.accountwebhook.adapter.`in`.web

import com.accountwebhook.adapter.`in`.web.dto.EventResponse
import com.accountwebhook.adapter.out.persistence.WebhookEventRepository
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/inbox")
class InboxQueryController(
    private val repo: WebhookEventRepository
) {
    @GetMapping("/events/{eventId}")
    fun getEvent(@PathVariable eventId: String): ResponseEntity<EventResponse> {
        val e = repo.findByEventId(eventId) ?: return ResponseEntity.notFound().build()

        return ResponseEntity.ok(
            EventResponse(
                eventId = e.eventId,
                eventType = e.eventType,
                status = e.status.name,
                attemptCount = e.attemptCount,
                errorMessage = e.lastError
            )
        )
    }
}