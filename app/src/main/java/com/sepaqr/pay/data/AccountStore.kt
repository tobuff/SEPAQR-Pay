package com.sepaqr.pay.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Speichert alle Konten samt Verwendungszwecken und Beträgen als JSON in den
 * SharedPreferences der App. Es wird nur lokal auf dem Gerät gespeichert.
 *
 * Fehlerhafte Einträge werden einzeln übersprungen: ein kaputter Datensatz darf nicht
 * die ganze Liste unlesbar machen.
 */
class AccountStore(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): List<Account> {
        val raw = prefs.getString(KEY_ACCOUNTS, null) ?: return emptyList()
        return runCatching { JSONArray(raw).mapObjects(::readAccount) }.getOrDefault(emptyList())
    }

    fun save(accounts: List<Account>) {
        val array = JSONArray()
        accounts.forEach { array.put(it.toJson()) }
        prefs.edit().putString(KEY_ACCOUNTS, array.toString()).apply()
    }

    private fun readAccount(json: JSONObject): Account = Account(
        id = json.idOrNew(),
        name = json.optString("name"),
        recipient = json.optString("recipient"),
        iban = json.optString("iban"),
        purposes = json.optJSONArray("purposes").orEmptyArray().mapObjects { item ->
            Purpose(id = item.idOrNew(), text = item.optString("text"))
        },
        amounts = json.optJSONArray("amounts").orEmptyArray().mapObjects { item ->
            Amount(id = item.idOrNew(), cents = item.optLong("cents"))
        },
    )

    private fun Account.toJson(): JSONObject = JSONObject()
        .put("id", id)
        .put("name", name)
        .put("recipient", recipient)
        .put("iban", iban)
        .put(
            "purposes",
            JSONArray().apply {
                purposes.forEach { put(JSONObject().put("id", it.id).put("text", it.text)) }
            },
        )
        .put(
            "amounts",
            JSONArray().apply {
                amounts.forEach { put(JSONObject().put("id", it.id).put("cents", it.cents)) }
            },
        )

    private companion object {
        const val PREFS_NAME = "sepaqr_pay"
        const val KEY_ACCOUNTS = "accounts_v1"
    }
}

/** Liest jedes Objekt einzeln; ein defekter Eintrag fällt still heraus. */
private fun <T> JSONArray.mapObjects(read: (JSONObject) -> T): List<T> =
    (0 until length()).mapNotNull { index ->
        runCatching { read(getJSONObject(index)) }.getOrNull()
    }

private fun JSONArray?.orEmptyArray(): JSONArray = this ?: JSONArray()

/**
 * Fehlt die ID oder ist sie leer, wird eine neue vergeben. Leere IDs würden in der Liste
 * doppelte Schlüssel erzeugen und Compose zum Absturz bringen.
 */
private fun JSONObject.idOrNew(): String = optString("id").ifBlank { newId() }
