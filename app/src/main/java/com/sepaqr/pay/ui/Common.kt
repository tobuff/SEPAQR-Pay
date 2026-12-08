package com.sepaqr.pay.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.sepaqr.pay.sepa.SepaQr
import kotlinx.coroutines.delay

/** Abstand zwischen Listeneinträgen; zugleich die Tauschschwelle beim Verschieben. */
val LIST_SPACING: Dp = 12.dp

/** Höhe der durchgehenden Buttons am unteren Rand, damit das Touch-Ziel groß genug ist. */
val BUTTON_HEIGHT: Dp = 56.dp

/**
 * Setzt den Fokus auf das einzige Eingabefeld eines Formulars und öffnet die Tastatur.
 *
 * Nur für Screens mit genau einem Feld gedacht: Wer den Screen öffnet, will tippen, und
 * muss das Feld nicht erst antippen. Die kurze Verzögerung ist nötig, weil das Fenster
 * beim ersten Frame noch nicht den Fokus hat und die Tastatur sonst nicht erscheint.
 */
@Composable
fun Modifier.focusedOnStart(): Modifier {
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(focusRequester) {
        delay(100)
        focusRequester.requestFocus()
        keyboard?.show()
    }
    return this.focusRequester(focusRequester)
}

/**
 * Rahmen für alle Screens: Titelleiste mit optionalem Zurück-Pfeil und optionalen
 * Aktionen, darunter der Inhalt mit dem passenden [PaddingValues].
 *
 * [tinted] färbt die Leiste wie auf den Listen-Screens ein; Formulare bleiben neutral.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScreenScaffold(
    title: String,
    onBack: (() -> Unit)? = null,
    tinted: Boolean = false,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable (PaddingValues) -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title) },
                navigationIcon = {
                    if (onBack != null) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    }
                },
                actions = actions,
                colors = if (tinted) {
                    TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        actionIconContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        navigationIconContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                } else {
                    TopAppBarDefaults.topAppBarColors()
                },
            )
        },
        content = content,
    )
}

/**
 * Aufbau eines Formulars: scrollbarer Inhalt, darunter Abbrechen/Bestätigen und ein
 * kurzer Hinweistext. Der Inhalt liefert nur die Eingabefelder.
 */
@Composable
fun FormScaffold(
    title: String,
    hint: String,
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
    cancelLabel: String = "Cancel",
    confirmLabel: String = "Save",
    content: @Composable ColumnScope.() -> Unit,
) {
    ScreenScaffold(title = title, onBack = onCancel) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            content()
            FormActions(
                modifier = Modifier.navigationBarsPadding().padding(top = 12.dp),
                cancelLabel = cancelLabel,
                confirmLabel = confirmLabel,
                onCancel = onCancel,
                onConfirm = onConfirm,
            )
            Text(
                text = hint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * Zeigt die IBAN in Vierergruppen an, ohne die Leerzeichen in den Text zu schreiben.
 *
 * Würde der Text selbst umformatiert, springt der Cursor nach jeder eingefügten
 * Leerstelle eine Position nach links (aus "AT012" wird "AT01 2", der Cursor landet
 * aber vor der 2). Die Transformation setzt die Trenner nur optisch, der gespeicherte
 * Text bleibt eine reine Zeichenkette und der Cursor läuft mit.
 */
private class IbanOffsetMapping(private val length: Int) : OffsetMapping {

    /** Länge der Anzeige inklusive der Trenner. */
    private val shownLength = length + (length - 1).coerceAtLeast(0) / 4

    override fun originalToTransformed(offset: Int): Int {
        val original = offset.coerceIn(0, length)
        return (original + (original - 1).coerceAtLeast(0) / 4).coerceIn(0, shownLength)
    }

    override fun transformedToOriginal(offset: Int): Int {
        val shown = offset.coerceIn(0, shownLength)
        val separators = if (shown <= 4) 0 else (shown - 5) / 5 + 1
        return (shown - separators).coerceIn(0, length)
    }
}

val IbanVisualTransformation = VisualTransformation { annotated ->
    val raw = annotated.text.take(SepaQr.MAX_IBAN)
    val shown = buildString {
        raw.forEachIndexed { index, char ->
            if (index > 0 && index % 4 == 0) append(' ')
            append(char)
        }
    }
    TransformedText(AnnotatedString(shown), IbanOffsetMapping(raw.length))
}

/** Grauer Hinweistext in der Mitte eines leeren Screens. */
@Composable
fun EmptyHint(text: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(32.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

/**
 * Karte für einen Listeneintrag. Der Titel ist hervorgehoben, die Zusatzzeilen
 * (Empfänger, IBAN) erscheinen gedämpft in Grau. Tippen auf die Karte öffnet den
 * Eintrag, die beiden Buttons bearbeiten bzw. löschen ihn.
 */
@Composable
fun EntryCard(
    title: String,
    onOpen: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    details: List<String> = emptyList(),
) {
    Card(modifier = modifier.fillMaxWidth().clickable(onClick = onOpen)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, top = 12.dp, end = 8.dp, bottom = 4.dp),
        ) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            details.forEach { detail ->
                Text(
                    text = detail,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(onClick = onEdit) { Text("Edit") }
                TextButton(
                    onClick = onDelete,
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error,
                    ),
                ) { Text("Delete") }
            }
        }
    }
}

@Composable
fun DeleteDialog(title: String, message: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("Delete", color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

/** Durchgehender Aktionsbutton am unteren Rand einer Liste. */
@Composable
fun WideButton(text: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(16.dp)
            .height(BUTTON_HEIGHT),
    ) {
        Text(text)
    }
}

/** Abbrechen/Speichern bzw. Zurück/Weiter am unteren Rand eines Formulars. */
@Composable
private fun FormActions(
    modifier: Modifier = Modifier,
    cancelLabel: String,
    confirmLabel: String,
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        OutlinedButton(onClick = onCancel, modifier = Modifier.weight(1f)) {
            Text(cancelLabel)
        }
        Button(onClick = onConfirm, modifier = Modifier.weight(1f)) {
            Text(confirmLabel)
        }
    }
}
