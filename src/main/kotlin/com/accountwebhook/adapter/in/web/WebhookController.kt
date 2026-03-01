package com.accountwebhook.adapter.`in`.web

import com.accountwebhook.adapter.out.persistence.WebhookEventStore
import com.accountwebhook.application.service.WebhookProcessor
import com.accountwebhook.config.WebhookProperties
import com.accountwebhook.domain.model.WebhookEventStatus
import com.accountwebhook.domain.model.WebhookEventType
import com.accountwebhook.domain.security.SignatureVerifier
import jakarta.validation.constraints.NotBlank
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestHeader
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/webhooks")
class WebhookController(
    private val verifier: SignatureVerifier,
    private val props: WebhookProperties,
    private val processor: WebhookProcessor,
    private val store: WebhookEventStore
) {

    @PostMapping("/account-changes")
    fun receive(
        @RequestHeader("X-Event-Id") @NotBlank eventId: String,
        @RequestHeader("X-Event-Type") @NotBlank eventType: String,
        @RequestHeader("X-Signature") @NotBlank signature: String,
        @RequestBody body: ByteArray
    ): ResponseEntity<Void> {
        if (!verifier.verify(body, signature)) {
            return ResponseEntity.status(401).build()
        }

        val type = WebhookEventType.valueOf(eventType)
        val payload = String(body, Charsets.UTF_8)

        // 1) 반드시 저장부터
        val saved = store.persistReceived(eventId, type, payload)

        // 2) 이미 처리된 이벤트면 바로 200 (idempotency 안정화)
        if (saved.status == WebhookEventStatus.DONE || saved.status == WebhookEventStatus.PROCESSING) {
            return ResponseEntity.ok().build()
        }

        // 3) 처리 시도
        return try {
            processor.claimAndProcess(eventId)
            ResponseEntity.ok().build()
        } catch (e: Exception) {
            if (props.respond2xxOnFailure) ResponseEntity.ok().build()
            else ResponseEntity.status(500).build()
        }
    }
}