package com.sepaqr.pay.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Speichert alle Konten samt Verwendungszwecken und Beträgen als JSON in den
 * SharedPreferences der App. Es wird nur lokal auf dem Gerät gespeichert.
 */
class AccountStore(context: Context) {

    private val prefs = context.getSharedPreferences("sepaqr_pay", Context.MODE_PRIVATE)

    fun load(): List<Account> {
        val raw = prefs.getString(KEY_ACCOUNTS, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            (0 until array.length()).map { index -> readAccount(array.getJSONObject(index)) }
        }.getOrDefault(emptyList())
    }

    fun save(accounts: List<Account>) {
        val array = JSONArray()
        accounts.forEach { array.put(writeAccount(it)) }
        prefs.edit().putString(KEY_ACCOUNTS, array.toString()).apply()
    }

    private fun writeAccount(account: Account): JSONObject {
        val purposes = JSONArray()
        account.purposes.forEach { purpose ->
            purposes.put(JSONObject().put("id", purpose.id).put("text", purpose.text))
        }
        val amounts = JSONArray()
        account.amounts.forEach { amount ->
            amounts.put(JSONObject().put("id", amount.id).put("cents", amount.cents))
        }
        return JSONObject()
            .put("id", account.id)
            .put("name", account.name)
            .put("recipient", account.recipient)
            .put("iban", account.iban)
            .put("purposes", purposes)
            .put("amounts", amounts)
    }

    private fun readAccount(json: JSONObject): Account {
        val purposes = mutableListOf<Purpose>()
        val purposeArray = json.optJSONArray("purposes") ?: JSONArray()
        for (index in 0 until purposeArray.length()) {
            val item = purposeArray.getJSONObject(index)
            purposes.add(Purpose(id = item.optString("id", newId()), text = item.optString("text")))
        }

        val amounts = mutableListOf<Amount>()
        val amountArray = json.optJSONArray("amounts") ?: JSONArray()
        for (index in 0 until amountArray.length()) {
            val item = amountArray.getJSONObject(index)
            amounts.add(Amount(id = item.optString("id", newId()), cents = item.optLong("cents", 0L)))
        }

        return Account(
            id = json.optString("id", newId()),
            name = json.optString("name"),
            recipient = json.optString("recipient"),
            iban = json.optString("iban"),
            purposes = purposes,
            amounts = amounts,
        )
    }

    private companion object {
        const val KEY_ACCOUNTS = "accounts_v1"
    }
}
