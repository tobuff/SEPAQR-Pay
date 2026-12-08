package com.sepaqr.pay.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/**
 * Zeigt die IBAN in Vierergruppen an, ohne die Leerzeichen in den Text zu schreiben.
 *
 * Würde der Text selbst umformatiert, springt der Cursor nach jeder eingefügten
 * Leerstelle eine Position nach links (aus "AT012" wird "AT01 2", der Cursor landet
 * aber vor der 2). Die Transformation setzt die Trenner nur optisch, der gespeicherte
 * Text bleibt eine reine Zeichenkette und der Cursor läuft mit.
 */
private class IbanOffsetMapping(private val length: Int) : OffsetMapping {

    private val shownLength = length + if (length <= 4) 0 else (length - 1) / 4

    override fun originalToTransformed(offset: Int): Int {
        val original = offset.coerceIn(0, length)
        return (original + (original - 1).coerceAtLeast(0) / 4).coerceIn(0, shownLength)
    }

    override fun transformedToOriginal(offset: Int): Int {
        val shown = offset.coerceIn(0, shownLength)
        val skipped = if (shown <= 4) 0 else (shown - 5) / 5 + 1
        return (shown - skipped).coerceIn(0, length)
    }
}

val IbanVisualTransformation = VisualTransformation { annotated ->
    val raw = annotated.text.take(34)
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
    details: List<String>,
    onOpen: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(modifier = modifier.fillMaxWidth().clickable(onClick = onOpen)) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, top = 12.dp, end = 8.dp, bottom = 4.dp),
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
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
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

/** Abbrechen/Speichern bzw. Zurück/Weiter am unteren Rand eines Formulars. */
@Composable
fun FormActions(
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
