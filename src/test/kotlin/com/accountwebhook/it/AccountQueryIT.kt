package com.accountwebhook.it

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.http.MediaType
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AccountQueryIT {

    @Autowired lateinit var mvc: MockMvc

    private val secret = "test-secret"
    private val om = jacksonObjectMapper()

    @Test
    fun `ACCOUNT_DELETED webhook should make account status DELETED`() {
        val eventId = "evt-acc-1"
        val accountKey = "acc-200"
        val body = """{"accountId":"$accountKey"}""".toByteArray()
        val sig = SigTestUtil.signSha256Base64(body, secret)

        // 1) 웹훅 요청
        mvc.post("/webhooks/account-changes") {
            contentType = MediaType.APPLICATION_JSON
            content = body
            header("X-Event-Id", eventId)
            header("X-Event-Type", "ACCOUNT_DELETED")
            header("X-Signature", sig)
        }.andExpect { status { isOk() } }

        // 2) 계정 조회 (반영 타이밍 고려)
        val node = eventually {
            val res = mvc.get("/accounts/$accountKey")
                .andExpect { status { isOk() } }
                .andReturn()
                .response
                .contentAsString

            om.readTree(res)
        }

        assertEquals(accountKey, node.get("accountKey").asText())
        assertEquals("DELETED", node.get("status").asText())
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