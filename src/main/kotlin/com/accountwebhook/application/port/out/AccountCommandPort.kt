package com.accountwebhook.application.port.out

interface AccountCommandPort {
    fun updateEmailForwarding(accountId: String, enabled: Boolean)
    fun deleteAccount(accountId: String)
    fun deleteAppleAccount(accountId: String)
}