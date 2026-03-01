package com.accountwebhook.it

import java.util.Base64
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

object SigTestUtil {
    fun signSha256Base64(body: ByteArray, secret: String): String {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(secret.toByteArray(Charsets.UTF_8), "HmacSHA256"))
        return "sha256=" + Base64.getEncoder().encodeToString(mac.doFinal(body))
    }
}