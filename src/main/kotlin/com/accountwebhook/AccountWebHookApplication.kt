package com.accountwebhook

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication

@SpringBootApplication
class AccountWebHookApplication

fun main(args: Array<String>) {
    runApplication<AccountWebHookApplication>(*args)
}