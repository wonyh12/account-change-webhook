package com.accountwebhook.adapter.`in`.web.dto

data class EventResponse(
    val eventId: String,
    val eventType: String,
    val status: String,
    val attemptCount: Int,
    val errorMessage: String?
)