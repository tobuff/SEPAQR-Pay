package com.sepaqr.pay.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.sepaqr.pay.data.Account
import com.sepaqr.pay.data.Purpose
import com.sepaqr.pay.sepa.SepaQr

@Composable
fun PurposesScreen(
    account: Account,
    onBack: () -> Unit,
    onAdd: () -> Unit,
    onEdit: (Purpose) -> Unit,
    onDelete: (Purpose) -> Unit,
    onOpen: (String) -> Unit,
    onCustom: () -> Unit,
    onMove: (Int, Int) -> Unit,
) {
    var pendingDelete by remember { mutableStateOf<Purpose?>(null) }
    val reorderState = rememberReorderState(onMove)

    ScreenScaffold(
        title = account.name,
        onBack = onBack,
        tinted = true,
        actions = {
            IconButton(onClick = onAdd) {
                Icon(Icons.Default.Add, contentDescription = "Add purpose")
            }
        },
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            if (account.purposes.isEmpty()) {
                EmptyHint(
                    text = "No saved purposes yet. Add one or enter a custom purpose.",
                    modifier = Modifier.weight(1f),
                )
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(LIST_SPACING),
                ) {
                    itemsIndexed(
                        items = account.purposes,
                        key = { _, purpose -> purpose.id },
                    ) { index, purpose ->
                        EntryCard(
                            modifier = Modifier.reorderable(
                                id = purpose.id,
                                index = index,
                                itemCount = account.purposes.size,
                                state = reorderState,
                            ),
                            title = purpose.text,
                            onOpen = { onOpen(purpose.text) },
                            onEdit = { onEdit(purpose) },
                            onDelete = { pendingDelete = purpose },
                        )
                    }
                }
            }

            WideButton(text = "Enter custom purpose", onClick = onCustom)
        }
    }

    pendingDelete?.let { purpose ->
        DeleteDialog(
            title = "Delete purpose?",
            message = "\"${purpose.text}\" will be removed from this account.",
            onConfirm = {
                onDelete(purpose)
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null },
        )
    }
}

@Composable
private fun PurposeTextField(
    text: String,
    onTextChange: (String) -> Unit,
    showErrors: Boolean,
) {
    val error = SepaQr.textError(text, SepaQr.MAX_PURPOSE)
    OutlinedTextField(
        value = text,
        onValueChange = { onTextChange(it.take(SepaQr.MAX_PURPOSE)) },
        label = { Text("Purpose") },
        placeholder = { Text("e.g. Invoice 4711") },
        minLines = 3,
        maxLines = 6,
        modifier = Modifier.fillMaxWidth().focusedOnStart(),
        isError = showErrors && error != null,
        supportingText = {
            Text(
                if (showErrors && error != null) {
                    error
                } else {
                    "${text.trim().length}/${SepaQr.MAX_PURPOSE}"
                },
            )
        },
    )
}

@Composable
fun PurposeFormScreen(
    title: String,
    initialText: String,
    onCancel: () -> Unit,
    onSave: (String) -> Unit,
) {
    var text by rememberSaveable(initialText) { mutableStateOf(initialText) }
    var showErrors by remember { mutableStateOf(false) }

    FormScaffold(
        title = title,
        hint = "SEPA allows up to ${SepaQr.MAX_PURPOSE} characters, single line. " +
            "Line breaks are replaced by spaces.",
        onCancel = onCancel,
        onConfirm = {
            showErrors = true
            if (SepaQr.textError(text, SepaQr.MAX_PURPOSE) == null) {
                onSave(SepaQr.sanitize(text, SepaQr.MAX_PURPOSE))
            }
        },
    ) {
        PurposeTextField(text = text, onTextChange = { text = it }, showErrors = showErrors)
    }
}

@Composable
fun CustomPurposeScreen(
    onBack: () -> Unit,
    onNext: (String) -> Unit,
) {
    var text by rememberSaveable { mutableStateOf("") }
    var showErrors by remember { mutableStateOf(false) }

    FormScaffold(
        title = "Custom purpose",
        hint = "This purpose is used for the QR code only and is not saved.",
        onCancel = onBack,
        onConfirm = {
            showErrors = true
            if (SepaQr.textError(text, SepaQr.MAX_PURPOSE) == null) {
                onNext(SepaQr.sanitize(text, SepaQr.MAX_PURPOSE))
            }
        },
        cancelLabel = "Back",
        confirmLabel = "Next",
    ) {
        PurposeTextField(text = text, onTextChange = { text = it }, showErrors = showErrors)
    }
}

