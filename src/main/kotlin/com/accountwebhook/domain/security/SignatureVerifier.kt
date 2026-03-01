package com.accountwebhook.domain.security

import java.util.Base64
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

class SignatureVerifier(
    private val secret: String
) {
    /**
     * Header format: "sha256=<BASE64(HMAC_SHA256(rawBody, secret))>"
     */
    fun verify(rawBody: ByteArray, signatureHeader: String?): Boolean {
        if (signatureHeader.isNullOrBlank()) return false

        val parts = signatureHeader.split("=", limit = 2)
        if (parts.size != 2) return false

        val algo = parts[0].trim().lowercase()
        val provided = parts[1].trim()
        if (algo != "sha256" || provided.isBlank()) return false

        val expected = hmacSha256Base64(rawBody, secret)
        return constantTimeEquals(expected, provided)
    }

    private fun hmacSha256Base64(data: ByteArray, secret: String): String {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(secret.toByteArray(Charsets.UTF_8), "HmacSHA256"))
        val bytes = mac.doFinal(data)
        return Base64.getEncoder().encodeToString(bytes)
    }

    private fun constantTimeEquals(a: String, b: String): Boolean {
        if (a.length != b.length) return false
        var diff = 0
        for (i in a.indices) diff = diff or (a[i].code xor b[i].code)
        return diff == 0
    }
}