package dev.kb896.airgestures

import java.util.Locale

private val bleAddress = Regex("(?:[0-9A-F]{2}:){5}[0-9A-F]{2}")
internal fun savedBandAddress(lastConnected: String?, imported: String?): String? =
    sequenceOf(lastConnected, imported).filterNotNull().map { it.trim().uppercase(Locale.ROOT) }
        .firstOrNull { bleAddress.matches(it) && it != "00:00:00:00:00:00" && it != "FF:FF:FF:FF:FF:FF" }
