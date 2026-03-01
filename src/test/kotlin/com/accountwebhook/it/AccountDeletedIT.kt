package com.accountwebhook.it

import com.accountwebhook.application.handler.AccountDeletedHandler
import com.accountwebhook.application.port.out.AccountCommandPort
import com.ninjasquad.springmockk.MockkBean
import com.ninjasquad.springmockk.SpykBean
import io.mockk.every
import io.mockk.just
import io.mockk.runs
import io.mockk.verify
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
class AccountDeletedIT {

    @Autowired lateinit var mvc: MockMvc

    @SpykBean
    lateinit var handler: AccountDeletedHandler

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
    fun `ACCOUNT_DELETED should invoke handler`() {
        val body = """{"accountId":"acc-1"}""".toByteArray()
        val sig = SigTestUtil.signSha256Base64(body, secret)

        mvc.post("/webhooks/account-changes") {
            contentType = MediaType.APPLICATION_JSON
            content = body
            header("X-Event-Id", "evt-del-1")
            header("X-Event-Type", "ACCOUNT_DELETED")
            header("X-Signature", sig)
        }.andExpect {
            status { isOk() }
        }

        verify(exactly = 1) { handler.handle(any()) }
    }
}