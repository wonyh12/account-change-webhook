package com.accountwebhook.adapter.`in`.web

import com.accountwebhook.adapter.`in`.web.dto.AccountResponse
import com.accountwebhook.adapter.out.persistence.AccountRepository
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/accounts")
class AccountQueryController(
    private val repo: AccountRepository
) {
    @GetMapping("/{accountKey}")
    fun getAccount(@PathVariable accountKey: String): ResponseEntity<AccountResponse> {
        val a = repo.findById(accountKey).orElse(null) ?: return ResponseEntity.notFound().build()

        return ResponseEntity.ok(
            AccountResponse(
                accountKey = a.accountKey,
                email = a.email,
                status = a.status
            )
        )
    }
}