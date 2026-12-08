package com.sepaqr.pay.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.sepaqr.pay.data.Account
import com.sepaqr.pay.data.Amount
import com.sepaqr.pay.sepa.SepaQr

@Composable
fun AmountsScreen(
    account: Account,
    purpose: String,
    onBack: () -> Unit,
    onAdd: () -> Unit,
    onEdit: (Amount) -> Unit,
    onDelete: (Amount) -> Unit,
    onOpen: (Long) -> Unit,
    onCustom: () -> Unit,
    onMove: (Int, Int) -> Unit,
) {
    var pendingDelete by remember { mutableStateOf<Amount?>(null) }
    val reorderState = rememberReorderState(onMove)

    ScreenScaffold(
        title = "Amounts",
        onBack = onBack,
        tinted = true,
        actions = {
            IconButton(onClick = onAdd) {
                Icon(Icons.Default.Add, contentDescription = "Add amount")
            }
        },
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            Text(
                text = purpose,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                modifier = Modifier.padding(start = 16.dp, top = 12.dp, end = 16.dp),
            )

            if (account.amounts.isEmpty()) {
                EmptyHint(
                    text = "No saved amounts yet. Add one or enter a custom amount.",
                    modifier = Modifier.weight(1f),
                )
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(LIST_SPACING),
                ) {
                    itemsIndexed(
                        items = account.amounts,
                        key = { _, amount -> amount.id },
                    ) { index, amount ->
                        EntryCard(
                            modifier = Modifier.reorderable(
                                id = amount.id,
                                index = index,
                                itemCount = account.amounts.size,
                                state = reorderState,
                            ),
                            title = SepaQr.formatCentsForDisplay(amount.cents),
                            onOpen = { onOpen(amount.cents) },
                            onEdit = { onEdit(amount) },
                            onDelete = { pendingDelete = amount },
                        )
                    }
                }
            }

            WideButton(text = "Enter custom amount", onClick = onCustom)
        }
    }

    pendingDelete?.let { amount ->
        DeleteDialog(
            title = "Delete amount?",
            message = "${SepaQr.formatCentsForDisplay(amount.cents)} will be removed " +
                "from this account.",
            onConfirm = {
                onDelete(amount)
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null },
        )
    }
}

@Composable
private fun AmountTextField(
    text: String,
    onTextChange: (String) -> Unit,
    showErrors: Boolean,
) {
    val error = SepaQr.amountError(text)
    OutlinedTextField(
        value = text,
        onValueChange = { onTextChange(it.filter { char -> char.isDigit() || char == '.' || char == ',' }) },
        label = { Text("Amount") },
        placeholder = { Text("0.00") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier.fillMaxWidth().focusedOnStart(),
        prefix = { Text("€") },
        isError = showErrors && error != null,
        supportingText = { if (showErrors && error != null) Text(error) },
    )
}

@Composable
fun AmountFormScreen(
    title: String,
    initialCents: Long?,
    onCancel: () -> Unit,
    onSave: (Long) -> Unit,
) {
    var text by rememberSaveable(initialCents) {
        mutableStateOf(initialCents?.let(SepaQr::formatCentsForInput).orEmpty())
    }
    var showErrors by remember { mutableStateOf(false) }

    FormScaffold(
        title = title,
        hint = "Amounts from ${SepaQr.AMOUNT_RANGE} euro, at most two decimals.",
        onCancel = onCancel,
        onConfirm = {
            showErrors = true
            SepaQr.parseAmountToCents(text)?.let(onSave)
        },
    ) {
        AmountTextField(text = text, onTextChange = { text = it }, showErrors = showErrors)
    }
}

@Composable
fun CustomAmountScreen(
    onBack: () -> Unit,
    onNext: (Long) -> Unit,
) {
    var text by rememberSaveable { mutableStateOf("") }
    var showErrors by remember { mutableStateOf(false) }

    FormScaffold(
        title = "Custom amount",
        hint = "This amount is used for the QR code only and is not saved.",
        onCancel = onBack,
        onConfirm = {
            showErrors = true
            SepaQr.parseAmountToCents(text)?.let(onNext)
        },
        cancelLabel = "Back",
        confirmLabel = "Next",
    ) {
        AmountTextField(text = text, onTextChange = { text = it }, showErrors = showErrors)
    }
}
