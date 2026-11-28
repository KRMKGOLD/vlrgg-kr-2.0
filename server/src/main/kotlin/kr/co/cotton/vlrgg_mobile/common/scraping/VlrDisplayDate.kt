package kr.co.cotton.vlrgg_mobile.common.scraping

import java.time.DateTimeException
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle
import java.util.Locale

/**
 * Parses VLR.GG numeric dates such as `2026/08/02` into ISO local date (`2026-08-02`). The value is a
 * calendar date in the display time zone VLR.GG chose for the requester, not an instant. Dates that do
 * not exist (`2026/02/30`) are rejected rather than adjusted.
 */
internal fun String.toVlrSlashDateOrNull(): String? = parseLocalDateOrNull(trim(), VLR_SLASH_DATE_FORMAT)

/**
 * Parses VLR.GG list publication dates. Only `July 13, 2026` (News list) and `2026/10/22` (Event and
 * Team news) are accepted.
 */
internal fun String.toVlrPublishedDateOrNull(): String? {
    val text = trim()
    return parseLocalDateOrNull(text, VLR_LONG_DATE_FORMAT) ?: parseLocalDateOrNull(text, VLR_SLASH_DATE_FORMAT)
}

private fun parseLocalDateOrNull(text: String, format: DateTimeFormatter): String? = try {
    LocalDate.parse(text, format).toString()
} catch (_: DateTimeException) {
    null
}

private val VLR_SLASH_DATE_FORMAT: DateTimeFormatter = DateTimeFormatter
    .ofPattern("uuuu/MM/dd", Locale.ENGLISH)
    .withResolverStyle(ResolverStyle.STRICT)

private val VLR_LONG_DATE_FORMAT: DateTimeFormatter = DateTimeFormatter
    .ofPattern("MMMM d, uuuu", Locale.ENGLISH)
    .withResolverStyle(ResolverStyle.STRICT)
