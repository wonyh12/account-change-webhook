package com.accountwebhook.config

import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties(prefix = "webhook")
data class WebhookProperties(
    val secret: String = "test-secret",
    val respond2xxOnFailure: Boolean = true
)