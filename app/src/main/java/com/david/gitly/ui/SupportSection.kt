package com.david.gitly.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.david.gitly.R
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel

/** Dónde recibir donaciones. Vacío = no se muestra. Son direcciones públicas: no hay nada secreto aquí. */
object Donations {
    const val LIGHTNING = "markedphrase145@walletofsatoshi.com"
    const val MONERO = ""
}

/** Una forma de donar en cripto: [uri] abre la cartera del móvil si hay alguna instalada. */
data class CryptoMethod(val symbol: String, val name: String, val address: String, val uri: String)

fun cryptoMethods(lightning: String = Donations.LIGHTNING, monero: String = Donations.MONERO): List<CryptoMethod> = buildList {
    if (lightning.isNotBlank()) add(CryptoMethod("⚡", "Lightning", lightning, "lightning:$lightning"))
    if (monero.isNotBlank()) add(CryptoMethod("ɱ", "Monero", monero, "monero:$monero"))
}

/** Contenido de la sección "Apoyar Gitly" de Ajustes (el título lo pone Ajustes). */
@Composable
fun SupportSection(methods: List<CryptoMethod> = cryptoMethods()) {
    if (methods.isEmpty()) return
    var qr by rememberSaveable { mutableStateOf<String?>(null) }
    Column {
        Text(stringResource(R.string.support_text), style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
        methods.forEach { m -> CryptoRow(m, onQr = { qr = m.name }) }
    }
    methods.firstOrNull { it.name == qr }?.let { m -> QrDialog(m) { qr = null } }
}

@Composable
private fun CryptoRow(m: CryptoMethod, onQr: () -> Unit) {
    val ctx = LocalContext.current
    ListItem(
        leadingContent = {
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer, modifier = Modifier.size(40.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Text(m.symbol, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSecondaryContainer)
                }
            }
        },
        headlineContent = { Text(m.name) },
        supportingContent = {
            Text(shortAddress(m.address), fontFamily = FontFamily.Monospace, maxLines = 1, overflow = TextOverflow.Ellipsis)
        },
        trailingContent = {
            Row {
                IconButton(onClick = { copy(ctx, m) }) { Icon(Icons.Outlined.ContentCopy, stringResource(R.string.support_copy)) }
                IconButton(onClick = onQr) { Icon(Icons.Outlined.QrCode2, stringResource(R.string.support_qr)) }
            }
        },
        // Tocar la fila abre la cartera; si no hay ninguna, copia la dirección.
        modifier = Modifier.clickable {
            val i = Intent(Intent.ACTION_VIEW, Uri.parse(m.uri)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (runCatching { ctx.startActivity(i) }.isFailure) copy(ctx, m)
        },
    )
}

@Composable
private fun QrDialog(m: CryptoMethod, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val bmp = remember(m.uri) { qrBitmap(m.uri) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${m.symbol} ${m.name}") },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                // Fondo blanco siempre: muchos lectores fallan con el QR invertido del modo oscuro.
                Box(Modifier.background(Color.White, RoundedCornerShape(12.dp)).padding(12.dp)) {
                    Image(bmp.asImageBitmap(), stringResource(R.string.support_qr), Modifier.size(240.dp), filterQuality = FilterQuality.None)
                }
                Text(m.address, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center, modifier = Modifier.padding(top = 12.dp))
            }
        },
        confirmButton = { TextButton(onClick = { copy(ctx, m) }) { Text(stringResource(R.string.support_copy), fontWeight = FontWeight.SemiBold) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.close)) } },
    )
}

/** Las direcciones de Monero son muy largas: principio…final. Las Lightning tipo email se dejan enteras. */
fun shortAddress(a: String): String = if (a.length <= 28 || '@' in a) a else a.take(10) + "…" + a.takeLast(10)

private fun copy(ctx: Context, m: CryptoMethod) {
    ctx.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText(m.name, m.address))
    Toast.makeText(ctx, ctx.getString(R.string.support_copied, m.name), Toast.LENGTH_SHORT).show()
}

fun qrBitmap(text: String, size: Int = 512): Bitmap {
    val hints = mapOf(EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M, EncodeHintType.MARGIN to 0)
    val matrix = QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, size, size, hints)
    val px = IntArray(matrix.width * matrix.height) { i ->
        if (matrix[i % matrix.width, i / matrix.width]) android.graphics.Color.BLACK else android.graphics.Color.WHITE
    }
    return Bitmap.createBitmap(px, matrix.width, matrix.height, Bitmap.Config.ARGB_8888)
}
