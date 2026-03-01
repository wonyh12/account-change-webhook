package com.accountwebhook.config

import com.accountwebhook.domain.security.SignatureVerifier
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration
@EnableConfigurationProperties(WebhookProperties::class)
class WebhookSecurityConfig {

    @Bean
    fun signatureVerifier(props: WebhookProperties): SignatureVerifier =
        SignatureVerifier(props.secret)
}