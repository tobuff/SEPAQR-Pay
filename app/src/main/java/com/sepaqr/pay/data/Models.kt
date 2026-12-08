package com.sepaqr.pay.data

import java.util.UUID

data class Purpose(
    val id: String,
    val text: String,
)

data class Amount(
    val id: String,
    val cents: Long,
)

data class Account(
    val id: String,
    val name: String,
    val recipient: String,
    val iban: String,
    val purposes: List<Purpose> = emptyList(),
    val amounts: List<Amount> = emptyList(),
) {
    companion object {
        fun create(name: String, recipient: String, iban: String): Account =
            Account(id = newId(), name = name, recipient = recipient, iban = iban)
    }
}

fun newId(): String = UUID.randomUUID().toString()
