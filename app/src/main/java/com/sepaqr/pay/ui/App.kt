package com.sepaqr.pay.ui

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.sepaqr.pay.data.Account
import com.sepaqr.pay.data.AccountStore
import com.sepaqr.pay.data.Amount
import com.sepaqr.pay.data.Purpose
import com.sepaqr.pay.data.newId
import com.sepaqr.pay.sepa.SepaQr
import java.io.Serializable

/**
 * Die Screens der App; der Stack darunter lebt in [App].
 *
 * Jeder Screen ist serialisierbar, damit der Stack ein Drehen des Geräts und den
 * Wiederaufbau nach Prozess-Ende übersteht und der Nutzer nicht auf die Kontenliste
 * zurückfällt.
 */
sealed interface Screen : Serializable {

    data object Accounts : Screen {
        /** Hält den Singleton beim Deserialisieren erhalten. */
        private fun readResolve(): Any = Accounts
    }

    data class AccountForm(val accountId: String?) : Screen
    data class Purposes(val accountId: String) : Screen
    data class PurposeForm(val accountId: String, val purposeId: String?) : Screen
    data class CustomPurpose(val accountId: String) : Screen
    data class Amounts(val accountId: String, val purpose: String) : Screen
    data class AmountForm(val accountId: String, val purpose: String, val amountId: String?) : Screen
    data class CustomAmount(val accountId: String, val purpose: String) : Screen
    data class Qr(val accountId: String, val purpose: String, val cents: Long) : Screen
}

@Composable
private fun MissingScreen(onHome: () -> Unit) {
    LaunchedEffect(Unit) { onHome() }
}

/**
 * Führt einen Screen aus, der ein gespeichertes Konto braucht. Wurde das Konto
 * inzwischen gelöscht, geht es zurück zur Kontenliste statt abzustürzen.
 */
@Composable
private fun AccountHost(
    accounts: List<Account>,
    accountId: String,
    onMissing: () -> Unit,
    content: @Composable (Account) -> Unit,
) {
    val account = accounts.firstOrNull { it.id == accountId }
    if (account == null) {
        MissingScreen(onMissing)
    } else {
        content(account)
    }
}

@Composable
fun App() {
    val context = LocalContext.current
    val store = remember(context) { AccountStore(context.applicationContext) }
    var accounts by remember { mutableStateOf(store.load()) }
    var stack by rememberSaveable { mutableStateOf(listOf<Screen>(Screen.Accounts)) }

    fun persist(updated: List<Account>) {
        accounts = updated
        store.save(updated)
    }

    fun go(screen: Screen) {
        stack = stack + screen
    }

    fun back() {
        if (stack.size > 1) stack = stack.dropLast(1)
    }

    fun home() {
        stack = stack.take(1)
    }

    fun accountOf(id: String?): Account? =
        id?.let { wanted -> accounts.firstOrNull { it.id == wanted } }

    fun update(account: Account) {
        persist(accounts.map { if (it.id == account.id) account else it })
    }

    BackHandler(enabled = stack.size > 1) { back() }

    when (val screen = stack.last()) {
        Screen.Accounts -> AccountsScreen(
            accounts = accounts,
            onAdd = { go(Screen.AccountForm(null)) },
            onEdit = { go(Screen.AccountForm(it.id)) },
            onDelete = { account -> persist(accounts.filterNot { it.id == account.id }) },
            onOpen = { go(Screen.Purposes(it.id)) },
            onMove = { from, to -> persist(accounts.moved(from, to)) },
        )

        is Screen.AccountForm -> AccountFormScreen(
            existing = accountOf(screen.accountId),
            onCancel = { back() },
            onSave = { name, recipient, iban ->
                val existing = accountOf(screen.accountId)
                val normalizedIban = SepaQr.normalizeIban(iban)
                if (existing == null) {
                    persist(accounts + Account.create(name, recipient, normalizedIban))
                } else {
                    update(
                        existing.copy(
                            name = name,
                            recipient = recipient,
                            iban = normalizedIban,
                        ),
                    )
                }
                back()
            },
        )

        is Screen.Purposes -> AccountHost(accounts, screen.accountId, ::home) { account ->
            PurposesScreen(
                account = account,
                onBack = { back() },
                onAdd = { go(Screen.PurposeForm(account.id, null)) },
                onEdit = { go(Screen.PurposeForm(account.id, it.id)) },
                onDelete = { purpose ->
                    update(account.copy(purposes = account.purposes.filterNot { it.id == purpose.id }))
                },
                onOpen = { text -> go(Screen.Amounts(account.id, text)) },
                onCustom = { go(Screen.CustomPurpose(account.id)) },
                onMove = { from, to ->
                    update(account.copy(purposes = account.purposes.moved(from, to)))
                },
            )
        }

        is Screen.PurposeForm -> AccountHost(accounts, screen.accountId, ::home) { account ->
            val existing = screen.purposeId?.let { id ->
                account.purposes.firstOrNull { it.id == id }
            }
            PurposeFormScreen(
                title = if (existing == null) "New purpose" else "Edit purpose",
                initialText = existing?.text.orEmpty(),
                onCancel = { back() },
                onSave = { text ->
                    val purposes = if (existing == null) {
                        account.purposes + Purpose(id = newId(), text = text)
                    } else {
                        account.purposes.map {
                            if (it.id == existing.id) it.copy(text = text) else it
                        }
                    }
                    update(account.copy(purposes = purposes))
                    back()
                },
            )
        }

        is Screen.CustomPurpose -> CustomPurposeScreen(
            onBack = { back() },
            onNext = { text ->
                go(Screen.Amounts(screen.accountId, SepaQr.sanitize(text, SepaQr.MAX_PURPOSE)))
            },
        )

        is Screen.Amounts -> AccountHost(accounts, screen.accountId, ::home) { account ->
            AmountsScreen(
                account = account,
                purpose = screen.purpose,
                onBack = { back() },
                onAdd = { go(Screen.AmountForm(account.id, screen.purpose, null)) },
                onEdit = { go(Screen.AmountForm(account.id, screen.purpose, it.id)) },
                onDelete = { amount ->
                    update(account.copy(amounts = account.amounts.filterNot { it.id == amount.id }))
                },
                onOpen = { cents -> go(Screen.Qr(account.id, screen.purpose, cents)) },
                onCustom = { go(Screen.CustomAmount(account.id, screen.purpose)) },
                onMove = { from, to ->
                    update(account.copy(amounts = account.amounts.moved(from, to)))
                },
            )
        }

        is Screen.AmountForm -> AccountHost(accounts, screen.accountId, ::home) { account ->
            val existing = screen.amountId?.let { id ->
                account.amounts.firstOrNull { it.id == id }
            }
            AmountFormScreen(
                title = if (existing == null) "New amount" else "Edit amount",
                initialCents = existing?.cents,
                onCancel = { back() },
                onSave = { cents ->
                    val amounts = if (existing == null) {
                        account.amounts + Amount(id = newId(), cents = cents)
                    } else {
                        account.amounts.map {
                            if (it.id == existing.id) it.copy(cents = cents) else it
                        }
                    }
                    update(account.copy(amounts = amounts))
                    back()
                },
            )
        }

        is Screen.CustomAmount -> CustomAmountScreen(
            onBack = { back() },
            onNext = { cents -> go(Screen.Qr(screen.accountId, screen.purpose, cents)) },
        )

        is Screen.Qr -> AccountHost(accounts, screen.accountId, ::home) { account ->
            QrScreen(
                recipient = account.recipient,
                iban = account.iban,
                purpose = screen.purpose,
                cents = screen.cents,
                onDone = { home() },
            )
        }
    }
}
