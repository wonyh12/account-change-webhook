package com.accountwebhook.adapter.`in`.web.dto

data class AccountResponse(
    val accountKey: String,
    val email: String?,
    val status: String
)