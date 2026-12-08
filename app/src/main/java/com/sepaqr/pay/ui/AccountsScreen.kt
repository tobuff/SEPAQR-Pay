package com.sepaqr.pay.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.sepaqr.pay.data.Account
import com.sepaqr.pay.sepa.SepaQr

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountsScreen(
    accounts: List<Account>,
    onAdd: () -> Unit,
    onEdit: (Account) -> Unit,
    onDelete: (Account) -> Unit,
    onOpen: (Account) -> Unit,
    onMove: (Int, Int) -> Unit,
) {
    var pendingDelete by remember { mutableStateOf<Account?>(null) }
    var showInfo by remember { mutableStateOf(false) }
    val reorderState = rememberReorderState(onMove)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Accounts") },
                actions = {
                    IconButton(onClick = { showInfo = true }) {
                        Icon(Icons.Default.Info, contentDescription = "About this app")
                    }
                    IconButton(onClick = onAdd) {
                        Icon(Icons.Default.Add, contentDescription = "Add account")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    actionIconContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
            )
        },
    ) { innerPadding ->
        val contentModifier = Modifier.fillMaxSize().padding(innerPadding)
        if (accounts.isEmpty()) {
            EmptyHint("Add a new account to get started.", contentModifier)
        } else {
            LazyColumn(
                modifier = contentModifier,
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                itemsIndexed(accounts, key = { _, account -> account.id }) { index, account ->
                    EntryCard(
                        modifier = Modifier.reorderable(
                            id = account.id,
                            index = index,
                            itemCount = accounts.size,
                            state = reorderState,
                        ),
                        title = account.name,
                        details = listOf(account.recipient, SepaQr.formatIban(account.iban)),
                        onOpen = { onOpen(account) },
                        onEdit = { onEdit(account) },
                        onDelete = { pendingDelete = account },
                    )
                }
            }
        }
    }

    if (showInfo) {
        AppInfoDialog(onDismiss = { showInfo = false })
    }

    pendingDelete?.let { account ->
        DeleteDialog(
            title = "Delete account?",
            message = "\"${account.name}\" and its saved purposes and amounts will be removed.",
            onConfirm = {
                onDelete(account)
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null },
        )
    }
}
