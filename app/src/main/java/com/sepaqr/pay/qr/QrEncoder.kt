package com.sepaqr.pay.qr

import android.graphics.Bitmap
import android.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel

/**
 * Rendert Text als QR-Code in ein Bitmap.
 *
 * ZXing liefert die Rohmatrix; sie wird mit einem ganzzahligen Faktor vergrößert, damit
 * alle Module exakt gleich breit sind (ungerade Modulbreiten erschweren das Scannen).
 * Der Ruhebereich von vier Modulen ist Teil des Bildes, und die UI zeichnet den Code
 * ohne Kantenglättung (FilterQuality.None), damit die Kanten scharf bleiben.
 */
object QrEncoder {

    /** Ruhebereich links/rechts/oben/unten in Modulen, so verlangt es die QR-Spezifikation. */
    private const val QUIET_ZONE_MODULES = 4

    /** Zielbreite des Bildes in Pixeln; wird auf ein Vielfaches der Modulzahl gerundet. */
    private const val TARGET_SIZE_PX = 1024

    /** Liefert null, wenn der Inhalt nicht als QR-Code kodiert werden kann. */
    fun encode(content: String): ImageBitmap? = runCatching {
        val hints = mapOf<EncodeHintType, Any>(
            EncodeHintType.CHARACTER_SET to "UTF-8",
            EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
            EncodeHintType.MARGIN to QUIET_ZONE_MODULES,
        )
        // Breite/Höhe 0: ZXing gibt die Matrix mit einem Pixel pro Modul zurück.
        val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, 0, 0, hints)

        val modules = matrix.width
        val pixels = IntArray(modules * modules) { Color.WHITE }
        for (y in 0 until matrix.height) {
            val rowOffset = y * modules
            for (x in 0 until matrix.width) {
                if (matrix.get(x, y)) pixels[rowOffset + x] = Color.BLACK
            }
        }

        val small = Bitmap.createBitmap(modules, modules, Bitmap.Config.ARGB_8888).apply {
            setPixels(pixels, 0, modules, 0, 0, modules, modules)
        }
        val scale = (TARGET_SIZE_PX / modules).coerceAtLeast(1)
        val size = modules * scale
        // filter = false: nächster Nachbar, also exakt scale Pixel pro Modul.
        Bitmap.createScaledBitmap(small, size, size, false).asImageBitmap()
    }.getOrNull()
}
