package com.sepaqr.pay.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sepaqr.pay.qr.QrEncoder
import com.sepaqr.pay.sepa.SepaQr

private fun Context.findActivity(): Activity? {
    var current: Context? = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return null
}

/**
 * Zeigt den fertigen GiroCode bildschirmfüllend auf weißem Grund an und setzt die
 * Fenster-Helligkeit auf 100 %, damit Scangeräte den Code zuverlässig lesen.
 */
@Composable
fun QrScreen(
    recipient: String,
    iban: String,
    purpose: String,
    cents: Long,
    onDone: () -> Unit,
) {
    val payload = remember(recipient, iban, purpose, cents) {
        SepaQr.buildPayload(recipient, iban, cents, purpose)
    }
    val qrImage = remember(payload) { QrEncoder.encode(payload) }

    val view = LocalView.current
    DisposableEffect(view) {
        val window = view.context.findActivity()?.window
        val previousBrightness = window?.attributes?.screenBrightness
        window?.let {
            val attributes = it.attributes
            attributes.screenBrightness = 1f
            it.attributes = attributes
            it.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            window?.let {
                val attributes = it.attributes
                attributes.screenBrightness =
                    previousBrightness ?: WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                it.attributes = attributes
                it.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
        }
    }

    Surface(modifier = Modifier.fillMaxSize(), color = Color.White) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Box(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                if (qrImage != null) {
                    Image(
                        bitmap = qrImage,
                        contentDescription = "SEPA QR code",
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f),
                        filterQuality = FilterQuality.None,
                    )
                } else {
                    Text(
                        text = "The QR code could not be generated.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color(0xFF1B1B1B),
                    )
                }
            }

            QrSummary(recipient = recipient, iban = iban, purpose = purpose, cents = cents)

            Button(
                onClick = onDone,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
            ) {
                Text("Done", style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

/**
 * Kurze Zusammenfassung der Daten, die im Code stecken. Sie steht unter dem Code und
 * ändert dessen Inhalt nicht; die Schriftfarben bleiben dunkel, weil der Screen
 * unabhängig vom App-Theme weiß hinterlegt ist.
 */
@Composable
private fun QrSummary(recipient: String, iban: String, purpose: String, cents: Long) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFFF2F2F2),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            SummaryRow("Recipient", recipient)
            SummaryRow("IBAN", SepaQr.formatIban(iban))
            SummaryRow("Purpose", purpose, maxLines = 4)
            SummaryRow("Amount", SepaQr.formatCentsForDisplay(cents))
        }
    }
}

@Composable
private fun SummaryRow(label: String, value: String, maxLines: Int = 2) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = Color(0xFF5F5F5F),
            modifier = Modifier.width(80.dp),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = Color(0xFF1B1B1B),
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
    }
}
