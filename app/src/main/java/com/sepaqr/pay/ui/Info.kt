package com.sepaqr.pay.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp

/** Public addresses shown in the info dialog. */
object AppLinks {
    const val FDROID = "https://f-droid.org/packages/com.sepaqr.pay/"
    const val GITHUB = "https://github.com/YOUR_GITHUB_USERNAME/SEPAQR-Pay"
}

private fun versionName(context: Context): String =
    runCatching {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName
    }.getOrNull().orEmpty()

private fun openLink(context: Context, url: String) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    } catch (_: ActivityNotFoundException) {
        // No browser installed; nothing sensible to do here.
    }
}

@Composable
private fun LinkButton(label: String, url: String) {
    val context = LocalContext.current
    TextButton(
        onClick = { openLink(context, url) },
        contentPadding = PaddingValues(0.dp),
    ) {
        Text(
            text = label,
            color = MaterialTheme.colorScheme.primary,
            textDecoration = TextDecoration.Underline,
        )
    }
}

/** Short, general information about the app plus links to its F-Droid and GitHub pages. */
@Composable
fun AppInfoDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val version = remember(context) { versionName(context) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("About SEPAQR Pay") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = if (version.isBlank()) "Version" else "Version $version",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "SEPAQR Pay turns your saved accounts, purposes and amounts " +
                        "into a SEPA QR code (GiroCode, EPC 069-12) that a banking app can scan.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = "Everything runs offline: no network, no permissions, no ads and " +
                        "no tracking. Your data stays on this device. Free software under the " +
                        "GPL-3.0 licence.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                LinkButton("F-Droid", AppLinks.FDROID)
                LinkButton("GitHub", AppLinks.GITHUB)
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
    )
}
