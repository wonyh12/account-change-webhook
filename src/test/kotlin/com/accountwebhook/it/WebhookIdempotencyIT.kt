package com.accountwebhook.it

import com.accountwebhook.adapter.out.persistence.WebhookEventRepository
import com.accountwebhook.application.port.out.AccountCommandPort
import com.ninjasquad.springmockk.MockkBean
import io.mockk.every
import io.mockk.just
import io.mockk.runs
import io.mockk.verify
import org.junit.jupiter.api.Assertions.assertEquals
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
class WebhookIdempotencyIT {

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
    fun `same eventId resend should handle only once`() {
        val eventId = "evt-dup-1"
        val body = """{"accountId":"acc-1"}""".toByteArray()
        val sig = SigTestUtil.signSha256Base64(body, secret)

        repeat(2) {
            mvc.post("/webhooks/account-changes") {
                contentType = MediaType.APPLICATION_JSON
                content = body
                header("X-Event-Id", eventId)
                header("X-Event-Type", "ACCOUNT_DELETED")
                header("X-Signature", sig)
            }.andExpect { status { isOk() } }
        }

        // 비즈니스 호출은 1회만
        eventually {
            verify(exactly = 1) { accountPort.deleteAccount(any()) }
        }

        // row도 1개만 (unique)
        eventually {
            val count = repo.findAll().count { it.eventId == eventId }
            assertEquals(1, count)
        }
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