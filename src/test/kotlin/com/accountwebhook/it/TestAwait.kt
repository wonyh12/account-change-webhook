package com.accountwebhook.it

import kotlin.system.measureTimeMillis

object TestAwait {
    fun <T> eventually(
        timeoutMs: Long = 1000,
        intervalMs: Long = 50,
        block: () -> T
    ): T {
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