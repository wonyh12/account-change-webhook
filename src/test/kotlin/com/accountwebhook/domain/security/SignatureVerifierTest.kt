package com.accountwebhook.domain.security

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import java.util.Base64
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

class SignatureVerifierTest {

    private val secret = "unit-test-secret"
    private val verifier = SignatureVerifier(secret)

    @Test
    fun `verify success`() {
        val body = """{"hello":"world"}""".toByteArray()
        val signature = "sha256=" + hmacSha256Base64(body, secret)
        assertTrue(verifier.verify(body, signature))
    }

    @Test
    fun `verify fail when body changed`() {
        val body = """{"hello":"world"}""".toByteArray()
        val signature = "sha256=" + hmacSha256Base64(body, secret)

        val changedBody = """{"hello":"WORLD"}""".toByteArray()
        assertFalse(verifier.verify(changedBody, signature))
    }

    @Test
    fun `verify fail when header missing`() {
        val body = """{"a":1}""".toByteArray()
        assertFalse(verifier.verify(body, null))
    }

    @Test
    fun `verify fail when header format invalid`() {
        val body = """{"a":1}""".toByteArray()
        assertFalse(verifier.verify(body, "badheader"))
        assertFalse(verifier.verify(body, "md5=xxx"))
    }

    private fun hmacSha256Base64(data: ByteArray, secret: String): String {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(secret.toByteArray(Charsets.UTF_8), "HmacSHA256"))
        return Base64.getEncoder().encodeToString(mac.doFinal(data))
    }
}