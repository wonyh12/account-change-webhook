package com.accountwebhook.adapter.out.persistence

import jakarta.persistence.*

@Entity
@Table(name = "account")
class AccountEntity(
    @Id
    @Column(name = "account_key", length = 128)
    var accountKey: String,

    @Column(name = "email", length = 256)
    var email: String? = null,

    @Column(name = "status", nullable = false, length = 32)
    var status: String = "ACTIVE"
)