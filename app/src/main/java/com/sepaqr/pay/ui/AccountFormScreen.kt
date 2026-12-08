package com.sepaqr.pay.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import com.sepaqr.pay.data.Account
import com.sepaqr.pay.sepa.SepaQr

@Composable
fun AccountFormScreen(
    existing: Account?,
    onCancel: () -> Unit,
    onSave: (name: String, recipient: String, iban: String) -> Unit,
) {
    var name by rememberSaveable(existing?.id) { mutableStateOf(existing?.name.orEmpty()) }
    var recipient by rememberSaveable(existing?.id) { mutableStateOf(existing?.recipient.orEmpty()) }
    var iban by rememberSaveable(existing?.id) {
        mutableStateOf(existing?.iban?.let(SepaQr::normalizeIban).orEmpty())
    }
    var showErrors by remember { mutableStateOf(false) }

    val nameError = if (name.isBlank()) "Required" else null
    val recipientError = SepaQr.textError(recipient, SepaQr.MAX_NAME)
    val ibanError = SepaQr.ibanError(iban)

    FormScaffold(
        title = if (existing == null) "New account" else "Edit account",
        hint = "The IBAN is checked with its checksum. BIC is not needed – " +
            "SEPA banks resolve it from the IBAN.",
        onCancel = onCancel,
        onConfirm = {
            showErrors = true
            if (nameError == null && recipientError == null && ibanError == null) {
                onSave(name.trim(), recipient.trim(), iban)
            }
        },
    ) {
        OutlinedTextField(
            value = name,
            onValueChange = { name = it.take(SepaQr.MAX_ACCOUNT_NAME) },
            label = { Text("Account name") },
            placeholder = { Text("e.g. Rent, Groceries") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            isError = showErrors && nameError != null,
            supportingText = { if (showErrors && nameError != null) Text(nameError) },
        )

        OutlinedTextField(
            value = recipient,
            onValueChange = { recipient = it.take(SepaQr.MAX_NAME) },
            label = { Text("Recipient name") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
            modifier = Modifier.fillMaxWidth(),
            isError = showErrors && recipientError != null,
            supportingText = {
                Text(
                    if (showErrors && recipientError != null) {
                        recipientError.orEmpty()
                    } else {
                        "${recipient.trim().length}/${SepaQr.MAX_NAME}"
                    },
                )
            },
        )

        OutlinedTextField(
            value = iban,
            onValueChange = { iban = SepaQr.normalizeIban(it).take(SepaQr.MAX_IBAN) },
            visualTransformation = IbanVisualTransformation,
            label = { Text("IBAN") },
            placeholder = { Text("AT00 0000 0000 0000 0000") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Characters,
                keyboardType = KeyboardType.Ascii,
            ),
            modifier = Modifier.fillMaxWidth(),
            isError = showErrors && ibanError != null,
            supportingText = { if (showErrors && ibanError != null) Text(ibanError) },
        )
    }
}
