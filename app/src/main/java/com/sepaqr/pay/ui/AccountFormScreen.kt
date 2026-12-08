package com.sepaqr.pay.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.sepaqr.pay.data.Account
import com.sepaqr.pay.sepa.SepaQr

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountFormScreen(
    existing: Account?,
    onCancel: () -> Unit,
    onSave: (name: String, recipient: String, iban: String) -> Unit,
) {
    var name by rememberSaveable(existing?.id) { mutableStateOf(existing?.name ?: "") }
    var recipient by rememberSaveable(existing?.id) { mutableStateOf(existing?.recipient ?: "") }
    var iban by rememberSaveable(existing?.id) {
        mutableStateOf(existing?.iban?.let { SepaQr.normalizeIban(it) } ?: "")
    }
    var showErrors by remember { mutableStateOf(false) }

    val nameError = if (name.isBlank()) "Required" else null
    val recipientError = SepaQr.textError(recipient, SepaQr.MAX_NAME)
    val ibanError = SepaQr.ibanError(iban)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (existing == null) "New account" else "Edit account") },
                navigationIcon = {
                    IconButton(onClick = onCancel) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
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
                            recipientError
                        } else {
                            "${recipient.trim().length}/${SepaQr.MAX_NAME}"
                        },
                    )
                },
            )

            OutlinedTextField(
                value = iban,
                onValueChange = { iban = SepaQr.normalizeIban(it).take(34) },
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

            FormActions(
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(top = 12.dp),
                cancelLabel = "Cancel",
                confirmLabel = "Save",
                onCancel = onCancel,
                onConfirm = {
                    showErrors = true
                    if (nameError == null && recipientError == null && ibanError == null) {
                        onSave(name.trim(), recipient.trim(), iban)
                    }
                },
            )

            Text(
                text = "The IBAN is checked with its checksum. BIC is not needed – " +
                    "SEPA banks resolve it from the IBAN.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
