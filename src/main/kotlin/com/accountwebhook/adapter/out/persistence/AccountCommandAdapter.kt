package com.accountwebhook.adapter.out.persistence

import com.accountwebhook.application.port.out.AccountCommandPort
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional

@Component
class AccountCommandAdapter(
    private val repo: AccountRepository
) : AccountCommandPort {

    @Transactional
    override fun updateEmailForwarding(accountId: String, enabled: Boolean) {
        val acc = repo.findById(accountId).orElse(AccountEntity(accountKey = accountId))
        acc.email = if (enabled) "enabled@example.com" else acc.email
        repo.save(acc)
    }

    @Transactional
    override fun deleteAccount(accountId: String) {
        val acc = repo.findById(accountId).orElse(AccountEntity(accountKey = accountId))
        acc.status = "DELETED"
        repo.save(acc)
    }

    @Transactional
    override fun deleteAppleAccount(accountId: String) {
        val acc = repo.findById(accountId).orElse(AccountEntity(accountKey = accountId))
        acc.status = "APPLE_DELETED"
        repo.save(acc)
    }
}