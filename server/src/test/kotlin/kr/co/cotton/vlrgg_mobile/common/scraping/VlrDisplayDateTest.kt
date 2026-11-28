package kr.co.cotton.vlrgg_mobile.common.scraping

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class VlrDisplayDateTest {

    @Test
    fun `published date accepts only the long English and numeric list forms`() {
        assertEquals("2026-07-13", "July 13, 2026".toVlrPublishedDateOrNull())
        assertEquals("2026-09-19", " September 19, 2026 ".toVlrPublishedDateOrNull())
        assertEquals("2026-10-22", "2026/10/22".toVlrPublishedDateOrNull())
        assertEquals("2028-02-29", "February 29, 2028".toVlrPublishedDateOrNull())
    }

    @Test
    fun `published date rejects other shapes and dates that do not exist`() {
        listOf(
            "February 30, 2026",
            "February 29, 2026",
            "2026/02/30",
            "2026/04/31",
            "Jul 13, 2026",
            "Sept 19, 2026",
            "13 July 2026",
            "2026-10-22",
            "2026/1/22",
            "16 hours ago",
            "",
        ).forEach { text -> assertNull(text.toVlrPublishedDateOrNull(), text) }
    }

    @Test
    fun `slash date is strict and never adjusts an invalid day`() {
        assertEquals("2026-08-02", "2026/08/02".toVlrSlashDateOrNull())
        assertEquals("2028-02-29", "2028/02/29".toVlrSlashDateOrNull())
        listOf("2026/02/30", "2026/02/29", "2026/13/01", "2026/8/2", "July 13, 2026", "").forEach { text ->
            assertNull(text.toVlrSlashDateOrNull(), text)
        }
    }
}
