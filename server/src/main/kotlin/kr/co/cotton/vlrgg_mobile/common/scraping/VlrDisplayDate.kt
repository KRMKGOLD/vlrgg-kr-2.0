package kr.co.cotton.vlrgg_mobile.common.scraping

import java.time.DateTimeException
import java.time.LocalDate
import java.time.MonthDay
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

/** Start and end of an Event period as ISO month-days (`--09-13`). [endDate] is null only for `TBD`. */
internal data class VlrEventPeriod(
    val startDate: String,
    val endDate: String?,
)

/**
 * Parses Event list and Series period labels: `Dec 17`, `Nov 5—16`, `Sep 13—Dec 25`, `Nov 1—TBD`.
 * The labels have no year and use an em dash. Any other shape yields null for both dates.
 */
internal fun String.toVlrEventListPeriodOrNull(): VlrEventPeriod? =
    EVENT_LIST_PERIOD.matchEntire(trim())?.toEventPeriodOrNull(allowsTbdEnd = true)

/**
 * Parses Event Detail period labels: `Dec 17, 2026`, `Nov 22–28, 2026`, `Sep 13 – Dec 25, 2026`.
 * The year is dropped. A start year, a TBD end, or any other shape yields null for both dates.
 */
internal fun String.toVlrEventDetailPeriodOrNull(): VlrEventPeriod? =
    EVENT_DETAIL_PERIOD.matchEntire(trim())?.toEventPeriodOrNull(allowsTbdEnd = false)

private fun MatchResult.toEventPeriodOrNull(allowsTbdEnd: Boolean): VlrEventPeriod? {
    val startMonth = MONTHS[groups["startMonth"]?.value] ?: return null
    val startDay = groups["startDay"]?.value?.toIntOrNull() ?: return null
    val start = monthDayOrNull(startMonth, startDay) ?: return null
    // Named groups must exist in the pattern, so only the list pattern is asked for `tbd`.
    if (allowsTbdEnd && groups["tbd"] != null) {
        return VlrEventPeriod(startDate = start.toString(), endDate = null)
    }

    val endDayText = groups["endDay"]?.value ?: return VlrEventPeriod(start.toString(), start.toString())
    val endMonth = groups["endMonth"]?.value?.let { name -> MONTHS[name] ?: return null } ?: startMonth
    val end = monthDayOrNull(endMonth, endDayText.toIntOrNull() ?: return null) ?: return null
    return VlrEventPeriod(startDate = start.toString(), endDate = end.toString())
}

private fun monthDayOrNull(month: Int, day: Int): MonthDay? = try {
    MonthDay.of(month, day)
} catch (_: DateTimeException) {
    null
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

/** Fixed English abbreviations, independent of JDK locale data (`Sep` vs `Sept`). */
private val MONTHS: Map<String, Int> = listOf(
    "Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec",
).withIndex().associate { (index, name) -> name to index + 1 }

private const val MONTH = "[A-Z][a-z]{2}"
private const val DAY = "[0-9]{1,2}"

private val EVENT_LIST_PERIOD = Regex(
    "(?<startMonth>$MONTH) (?<startDay>$DAY)" +
        "(?: ?— ?(?:(?<tbd>TBD)|(?:(?<endMonth>$MONTH) )?(?<endDay>$DAY)))?",
)

private val EVENT_DETAIL_PERIOD = Regex(
    "(?<startMonth>$MONTH) (?<startDay>$DAY)" +
        "(?: ?– ?(?:(?<endMonth>$MONTH) )?(?<endDay>$DAY))?, [0-9]{4}",
)
