package com.accountwebhook.it

import com.accountwebhook.adapter.out.persistence.WebhookEventRepository
import com.accountwebhook.application.port.out.AccountCommandPort
import com.accountwebhook.domain.model.WebhookEventStatus
import com.ninjasquad.springmockk.MockkBean
import io.mockk.every
import io.mockk.just
import io.mockk.runs
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.http.MediaType
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.post

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class WebhookFailureIT {

    @Autowired lateinit var mvc: MockMvc
    @Autowired lateinit var repo: WebhookEventRepository

    @MockkBean lateinit var accountPort: AccountCommandPort

    private val secret = "test-secret"

    @BeforeEach
    fun stubPorts() {
        every { accountPort.deleteAccount(any()) } just runs
        every { accountPort.updateEmailForwarding(any(), any()) } just runs
        every { accountPort.deleteAppleAccount(any()) } just runs
    }

    @Test
    fun `when handler fails should mark FAILED`() {
        every { accountPort.deleteAccount(any()) } throws RuntimeException("forced-failure")

        val eventId = "evt-fail-1"
        val body = """{"accountId":"acc-9"}""".toByteArray()
        val sig = SigTestUtil.signSha256Base64(body, secret)

        mvc.post("/webhooks/account-changes") {
            contentType = MediaType.APPLICATION_JSON
            content = body
            header("X-Event-Id", eventId)
            header("X-Event-Type", "ACCOUNT_DELETED")
            header("X-Signature", sig)
        }.andExpect { status { isOk() } } // test profile respond-2xx-on-failure: true 권장

        val saved = eventually {
            repo.findByEventId(eventId) ?: error("not saved yet")
        }

        assertEquals(WebhookEventStatus.FAILED, saved.status)
        assertTrue(saved.lastError?.contains("forced-failure") == true)
    }

    private fun <T> eventually(timeoutMs: Long = 1500, intervalMs: Long = 50, block: () -> T): T {
        val start = System.currentTimeMillis()
        var last: Throwable? = null
        while (System.currentTimeMillis() - start < timeoutMs) {
            try {
                return block()
            } catch (t: Throwable) {
                last = t
                Thread.sleep(intervalMs)
            }
        }
        throw last ?: IllegalStateException("eventually timeout")
    }
}