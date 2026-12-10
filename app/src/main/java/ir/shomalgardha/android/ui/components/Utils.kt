package ir.shomalgardha.android.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.ContextCompat
import ir.shomalgardha.android.data.model.HtmlText
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

object Fa {
    private val digits = "۰۱۲۳۴۵۶۷۸۹".toCharArray()
    fun num(value: Number): String = convert(value.toString())
    fun num(value: Int): String = convert(value.toString())
    fun num(value: String): String = convert(value)
    private fun convert(s: String): String = s.map { c ->
        if (c in '0'..'9') digits[c - '0'] else when (c) { '.' -> '٫'; ',' -> '٬'; else -> c }
    }.joinToString("")
    fun int(value: Long): String {
        val s = value.toString(); val out = StringBuilder()
        s.reversed().forEachIndexed { i, c ->
            if (i > 0 && i % 3 == 0) out.append('٬')
            out.append(if (c in '0'..'9') digits[c - '0'] else c)
        }
        return out.reverse().toString()
    }
}

/** Human distance in Persian: "۳۵۰ متر" / "۲٫۴ کیلومتر". */
fun formatDistance(meters: Double): String = when {
    meters < 1000 -> "${Fa.num(Math.round(meters).toInt())} متر"
    meters < 10000 -> {
        val km = meters / 1000.0
        val txt = if (km % 1.0 == 0.0) km.toInt().toString() else String.format("%.1f", km)
        "${Fa.num(txt)} کیلومتر"
    }
    else -> "${Fa.int(Math.round(meters / 1000.0))} کیلومتر"
}

/** Haversine great-circle distance in meters. */
fun haversineMeters(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
    val r = 6371000.0
    val dLat = Math.toRadians(lat2 - lat1)
    val dLng = Math.toRadians(lng2 - lng1)
    val a = sin(dLat / 2).pow(2) + cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLng / 2).pow(2)
    return 2 * r * asin(sqrt(a))
}

fun plainExcerpt(html: String, maxLen: Int = 160): String {
    val text = HtmlText.decodeEntities(html).replace(Regex("\\s+"), " ").trim()
    return if (text.length > maxLen) text.take(maxLen).trimEnd() + "…" else text
}

fun openExternal(context: Context, url: String?) {
    if (url.isNullOrBlank()) return
    val fixed = if (url.startsWith("http")) url else "https://$url"
    runCatching {
        ContextCompat.startActivity(context, Intent(Intent.ACTION_VIEW, Uri.parse(fixed)), null)
    }
}

fun dial(context: Context, phone: String) {
    if (phone.isBlank()) return
    runCatching {
        ContextCompat.startActivity(
            context,
            Intent(Intent.ACTION_DIAL, Uri.parse("tel:${phone.replace(" ", "")}")), null)
    }
}

/** Geo intent first (opens Maps/Neshan/Balad chooser), web URL as fallback. */
fun openMaps(context: Context, lat: Double?, lng: Double?, label: String, webUrl: String?) {
    if (lat != null && lng != null) {
        val geo = Uri.parse("geo:$lat,$lng?q=$lat,$lng(${Uri.encode(label)})")
        val intent = Intent(Intent.ACTION_VIEW, geo).setPackage("com.google.android.apps.maps")
        if (runCatching { ContextCompat.startActivity(context, intent, null) }.isSuccess) return
        val generic = Intent(Intent.ACTION_VIEW, geo)
        if (runCatching { ContextCompat.startActivity(context, generic, null) }.isSuccess) return
    }
    openExternal(context, webUrl ?: if (lat != null && lng != null)
        "https://www.google.com/maps/search/?api=1&query=$lat,$lng" else null)
}

fun openInstagram(context: Context, handle: String) {
    val clean = handle.trim().trimStart('@')
    if (clean.isBlank()) return
    val app = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.instagram.com/$clean/"))
        .setPackage("com.instagram.android")
    if (runCatching { ContextCompat.startActivity(context, app, null) }.isSuccess) return
    openExternal(context, "https://www.instagram.com/$clean/")
}

/** Digits (with optional leading +) count >= 5 — good enough to offer a dial action. */
fun isValidPhone(phone: String): Boolean {
    val cleaned = phone.trim().replace(Regex("[^0-9+]"), "")
    return cleaned.count { it.isDigit() } >= 5
}

/** Instagram handle (with or without @). */
fun isValidInstagram(handle: String): Boolean {
    val clean = handle.trim().trimStart('@').substringBefore('/')
    return clean.isNotEmpty() && clean.matches(Regex("[A-Za-z0-9._]+"))
}
