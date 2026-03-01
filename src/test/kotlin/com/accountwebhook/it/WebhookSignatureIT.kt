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
class WebhookSignatureIT {

    @Autowired lateinit var mvc: MockMvc
    @Autowired lateinit var repo: WebhookEventRepository

    @MockkBean
    lateinit var accountPort: AccountCommandPort

    private val secret = "test-secret"

    @BeforeEach
    fun stubPorts() {
        every { accountPort.deleteAccount(any()) } just runs
        every { accountPort.updateEmailForwarding(any(), any()) } just runs
        every { accountPort.deleteAppleAccount(any()) } just runs
    }

    @Test
    fun `signature valid should persist`() {
        val eventId = "evt-sig-1"
        val body = """{"accountId":"acc-1"}""".toByteArray()
        val sig = SigTestUtil.signSha256Base64(body, secret)

        mvc.post("/webhooks/account-changes") {
            contentType = MediaType.APPLICATION_JSON
            content = body
            header("X-Event-Id", eventId)
            header("X-Event-Type", "ACCOUNT_DELETED")
            header("X-Signature", sig)
        }.andExpect {
            status { isOk() }
        }

        val saved = repo.findByEventId(eventId)
        assertNotNull(saved)
        assertTrue(
            saved!!.status == WebhookEventStatus.RECEIVED ||
                    saved.status == WebhookEventStatus.PROCESSING ||
                    saved.status == WebhookEventStatus.DONE
        )
    }
}