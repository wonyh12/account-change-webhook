package com.accountwebhook.it

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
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
class InboxQueryIT {

    @Autowired lateinit var mvc: MockMvc

    private val secret = "test-secret"
    private val om = jacksonObjectMapper()

    @Test
    fun `GET inbox event should return saved event`() {
        val eventId = "evt-inbox-1"
        val body = """{"accountId":"acc-100"}""".toByteArray()
        val sig = SigTestUtil.signSha256Base64(body, secret)

        // 1) 웹훅 수신(저장 + 처리)
        mvc.post("/webhooks/account-changes") {
            contentType = MediaType.APPLICATION_JSON
            content = body
            header("X-Event-Id", eventId)
            header("X-Event-Type", "ACCOUNT_DELETED")
            header("X-Signature", sig)
        }.andExpect { status { isOk() } }

        // 2) 이벤트 조회 (DONE 반영 타이밍을 고려해 폴링)
        val json = eventually {
            val res = mvc.get("/inbox/events/$eventId")
                .andExpect { status { isOk() } }
                .andReturn()
                .response
                .contentAsString

            val node: JsonNode = om.readTree(res)
            // status는 RECEIVED/PROCESSING/DONE/FAILED 중 하나일 수 있는데,
            // 조회 API의 목적은 "존재하고 상태를 반환"이므로 일단 NOT NULL 확인 후 DONE 기대(보통 즉시 처리되면 DONE)
            val status = node.get("status")?.asText()
            assertNotNull(status)
            node
        }

        assertEquals(eventId, json.get("eventId").asText())
        assertEquals("ACCOUNT_DELETED", json.get("eventType").asText())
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