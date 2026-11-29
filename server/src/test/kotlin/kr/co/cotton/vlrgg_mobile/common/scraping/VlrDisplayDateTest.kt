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
    fun `event list period reads the four list forms`() {
        assertEquals(VlrEventPeriod("--11-05", "--11-16"), "Nov 5—16".toVlrEventListPeriodOrNull())
        assertEquals(VlrEventPeriod("--09-13", "--12-25"), "Sep 13—Dec 25".toVlrEventListPeriodOrNull())
        assertEquals(VlrEventPeriod("--12-17", "--12-17"), " Dec 17 ".toVlrEventListPeriodOrNull())
        assertEquals(VlrEventPeriod("--11-01", null), "Nov 1—TBD".toVlrEventListPeriodOrNull())
        assertEquals(VlrEventPeriod("--12-28", "--01-05"), "Dec 28—Jan 5".toVlrEventListPeriodOrNull())
        assertEquals(VlrEventPeriod("--02-29", "--03-02"), "Feb 29—Mar 2".toVlrEventListPeriodOrNull())
    }

    @Test
    fun `event list period yields no dates for unknown shapes or impossible days`() {
        listOf(
            "Feb 30",
            "Apr 31",
            "Jan 30—Feb 30",
            "Apr 1—31",
            "TBD—Nov 1",
            "TBD",
            "Sept 13—Dec 25",
            "sep 13—Dec 25",
            "Sep 13-Dec 25",
            "Sep 13—Dec",
            "Sep 13—Dec 25—Dec 30",
            "Nov 1—TBD, 2026",
            "Sep 13 – Dec 25, 2026",
            "",
        ).forEach { label -> assertNull(label.toVlrEventListPeriodOrNull(), label) }
    }

    @Test
    fun `event detail period reads verified detail forms and drops the year`() {
        assertEquals(VlrEventPeriod("--09-13", "--12-25"), "Sep 13 – Dec 25, 2026".toVlrEventDetailPeriodOrNull())
        assertEquals(VlrEventPeriod("--11-22", "--11-28"), "Nov 22–28, 2026".toVlrEventDetailPeriodOrNull())
        assertEquals(VlrEventPeriod("--12-17", "--12-17"), "Dec 17, 2026".toVlrEventDetailPeriodOrNull())
        assertEquals(VlrEventPeriod("--02-29", "--02-29"), "Feb 29, 2028".toVlrEventDetailPeriodOrNull())
    }

    @Test
    fun `event detail period yields no dates for unverified or impossible forms`() {
        listOf(
            "Dec 28, 2026 – Jan 5, 2027",
            "Nov 1 – TBD, 2027",
            "Nov 1 – TBD",
            "Feb 30, 2026",
            "Apr 1–31, 2026",
            "Sep 13 – Dec 25",
            "Sep 13—Dec 25, 2026",
            "Sep 13 – Dec 25, 26",
            "Nov 5—16",
            "",
        ).forEach { label -> assertNull(label.toVlrEventDetailPeriodOrNull(), label) }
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
