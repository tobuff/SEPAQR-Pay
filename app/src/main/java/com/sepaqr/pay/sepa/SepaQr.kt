package com.sepaqr.pay.sepa

import java.math.BigDecimal
import java.math.RoundingMode

/**
 * Erzeugt den Nutzinhalt eines SEPA-QR-Codes (EPC069-12, "GiroCode") und prüft die Eingaben.
 *
 * Aufbau des Codes, Feld für Feld mit Zeilenumbruch (LF) abgeschlossen:
 *  1 Service-Tag        "BCD"
 *  2 Version            "002"
 *  3 Zeichensatz        "1" = UTF-8
 *  4 Identifikation     "SCT" (SEPA Credit Transfer)
 *  5 BIC                optional (seit 2016), bleibt hier leer
 *  6 Empfängername      max. 70 Zeichen
 *  7 IBAN               max. 34 Zeichen
 *  8 Betrag             "EUR" + Betrag mit Punkt, max. 12 Zeichen
 *  9 Zweck-Code         hier nicht genutzt
 * 10 Strukturierte Ref. hier nicht genutzt
 * 11 Verwendungszweck   max. 140 Zeichen
 * 12 Zusatzinformation  hier nicht genutzt
 * Leere Felder am Ende dürfen entfallen, leere Felder davor bleiben als Leerzeile stehen.
 * Nach dem letzten gefüllten Feld folgt kein Zeilenumbruch mehr.
 */
object SepaQr {

    const val MAX_NAME = 70
    const val MAX_PURPOSE = 140
    const val MAX_ACCOUNT_NAME = 40
    const val MAX_IBAN = 34

    /** Betragsgrenzen laut Spezifikation: 12 Zeichen im Betragsfeld inklusive "EUR". */
    private const val MAX_AMOUNT_CENTS = 99_999_999L

    /** Für Hinweistexte in der Oberfläche, z. B. "0.01 to 999999.99". */
    const val AMOUNT_RANGE = "0.01 to 999999.99"

    private val IBAN_PATTERN = Regex("^[A-Z]{2}[0-9]{2}[A-Z0-9]{11,30}$")
    private val AMOUNT_PATTERN = Regex("^[0-9]{1,6}(\\.[0-9]{0,2})?$")

    /**
     * Zeichenvorrat für Name und Verwendungszweck. EPC069-12 empfiehlt
     * a-z, A-Z, 0-9, "/ - ? : ( ) . , ' +" und Leerzeichen; zusätzlich sind
     * Umlaute/Akzente und übliche Satzzeichen (z. B. "&") erlaubt, weil der Code
     * UTF-8 nutzt. Gesperrt bleiben Steuerzeichen, Emojis und Zeilenumbrüche.
     */
    private val TEXT_PATTERN = Regex("""^[\x20-\x7EÀ-ÖØ-öø-ÿ]*$""")

    fun normalizeIban(input: String): String = input.filter { it.isLetterOrDigit() }.uppercase()

    /** IBAN in Vierergruppen für die Anzeige. */
    fun formatIban(input: String): String =
        normalizeIban(input).take(MAX_IBAN).chunked(4).joinToString(" ")

    /** Prüft Aufbau und Prüfziffer (Modulo 97) der IBAN. */
    fun isValidIban(input: String): Boolean {
        val iban = normalizeIban(input)
        if (!IBAN_PATTERN.matches(iban)) return false

        val rearranged = iban.substring(4) + iban.substring(0, 4)
        var remainder = 0
        for (char in rearranged) {
            val value = if (char in '0'..'9') char - '0' else char - 'A' + 10
            remainder = if (value >= 10) {
                (remainder * 100 + value) % 97
            } else {
                (remainder * 10 + value) % 97
            }
        }
        return remainder == 1
    }

    fun ibanError(input: String): String? = when {
        input.isBlank() -> "Required"
        !isValidIban(input) -> "This is not a valid IBAN"
        else -> null
    }

    /** Akzeptiert "12,50", "12.50" und "12"; liefert null bei ungültigem Betrag. */
    fun parseAmountToCents(input: String): Long? {
        val cleaned = input.trim()
            .replace(" ", "")
            .replace("\u00A0", "")
            .replace("€", "")
            .replace(',', '.')
            .trimEnd('.')
        if (!AMOUNT_PATTERN.matches(cleaned)) return null

        val cents = cleaned.toBigDecimalOrNull()
            ?.movePointRight(2)
            ?.setScale(0, RoundingMode.UNNECESSARY)
            ?.toLong()
            ?: return null
        return cents.takeIf { it in 1..MAX_AMOUNT_CENTS }
    }

    fun amountError(input: String): String? = when {
        input.isBlank() -> "Required"
        parseAmountToCents(input) == null -> "Enter an amount from $AMOUNT_RANGE"
        else -> null
    }

    /** Betrag mit zwei Nachkommastellen, z. B. "12.50". */
    private fun plainAmount(cents: Long): String =
        BigDecimal(cents)
            .movePointLeft(2)
            .setScale(2, RoundingMode.UNNECESSARY)
            .toPlainString()

    /** Betrag im Code-Format, z. B. "EUR12.50". */
    fun formatCentsForCode(cents: Long): String = "EUR" + plainAmount(cents)

    /** Betrag für die Anzeige, z. B. "€12.50". */
    fun formatCentsForDisplay(cents: Long): String = "€" + plainAmount(cents)

    /** Betrag für ein Eingabefeld, z. B. "12.50". */
    fun formatCentsForInput(cents: Long): String = plainAmount(cents)

    /** Prüft Name bzw. Verwendungszweck: Pflichtfeld, Länge und zulässige Zeichen. */
    fun textError(value: String, maxLength: Int): String? {
        val cleaned = sanitize(value, maxLength)
        return when {
            cleaned.isBlank() -> "Required"
            value.trim().length > maxLength -> "At most $maxLength characters"
            !TEXT_PATTERN.matches(cleaned) ->
                "Only letters, digits and common punctuation are supported by SEPA"
            else -> null
        }
    }

    /** Entfernt Zeilenumbrüche (sie würden den Code zerstören) und begrenzt die Länge. */
    fun sanitize(value: String, maxLength: Int): String =
        value.replace("\r", " ").replace("\n", " ").replace("\t", " ").trim().take(maxLength)

    fun buildPayload(recipientName: String, iban: String, cents: Long, purpose: String): String {
        val lines = mutableListOf(
            "BCD",
            "002",
            "1",
            "SCT",
            "", // BIC ist optional
            sanitize(recipientName, MAX_NAME),
            normalizeIban(iban).take(MAX_IBAN),
            formatCentsForCode(cents),
            "", // Zweck-Code, nicht genutzt
            "", // strukturierte Referenz, nicht genutzt
            sanitize(purpose, MAX_PURPOSE),
        )

        // Leere Felder am Ende sind optional, alle davor müssen erhalten bleiben.
        while (lines.size > 8 && lines.last().isEmpty()) {
            lines.removeAt(lines.lastIndex)
        }
        // Kein Zeilenumbruch hinter dem letzten gefüllten Feld (EPC069-12).
        return lines.joinToString("\n")
    }
}
