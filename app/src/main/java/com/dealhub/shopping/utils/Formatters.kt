package com.dealhub.shopping.utils

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.core.content.FileProvider
import com.dealhub.shopping.data.models.Country
import java.io.File
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

fun formatPrice(amount: Double, currencyCode: String, isArabic: Boolean): String {
    val nf = NumberFormat.getNumberInstance(if (isArabic) Locale("ar") else Locale.US).apply {
        minimumFractionDigits = if (amount % 1.0 == 0.0) 0 else 2
        maximumFractionDigits = 2
    }
    val formatted = nf.format(amount)
    val unit = if (isArabic && currencyCode == "QAR") "ر.ق" else currencyCode
    return if (isArabic) "$formatted $unit" else "$unit $formatted"
}

fun formatExpiryDate(millis: Long, isArabic: Boolean): String {
    if (millis <= 0L) return if (isArabic) "ساري" else "Active"
    val locale = if (isArabic) Locale("ar") else Locale.US
    val sdf = SimpleDateFormat("dd MMM yyyy", locale)
    return sdf.format(Date(millis))
}

fun daysRemaining(millis: Long): Long {
    if (millis <= 0L) return 30L
    val diff = millis - System.currentTimeMillis()
    return (diff / (1000L * 60L * 60L * 24L)).coerceAtLeast(0L)
}

fun Country.currencyDisplay(isArabic: Boolean): String =
    if (isArabic && currencySymbolAr.isNotBlank()) currencySymbolAr else currencyCode

fun copyTextToClipboard(context: Context, label: String, text: String, confirmationMessage: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
    Toast.makeText(context, confirmationMessage, Toast.LENGTH_SHORT).show()
}

fun shareText(context: Context, title: String, body: String) {
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        action = Intent.ACTION_SEND
        putExtra(Intent.EXTRA_SUBJECT, title)
        putExtra(Intent.EXTRA_TEXT, body)
        type = "text/plain"
    }
    context.startActivity(Intent.createChooser(sendIntent, title))
}

fun openExternalUrl(context: Context, rawUrl: String) {
    val trimmed = rawUrl.trim()
    if (!trimmed.startsWith("https://", ignoreCase = true) && !trimmed.startsWith("http://", ignoreCase = true)) {
        Toast.makeText(context, "Invalid link URL", Toast.LENGTH_SHORT).show()
        return
    }
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(trimmed))
    runCatching { context.startActivity(intent) }
        .onFailure { Toast.makeText(context, "Unable to open link", Toast.LENGTH_SHORT).show() }
}

fun exportCsvAndShare(context: Context, fileName: String, csvContent: String) {
    runCatching {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, fileName)
        file.writeText(csvContent, Charsets.UTF_8)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, fileName))
    }.onFailure {
        Toast.makeText(context, it.localizedMessage ?: "CSV export failed", Toast.LENGTH_SHORT).show()
    }
}
