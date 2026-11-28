package kr.co.cotton.vlrgg_mobile.feature.teams

import kr.co.cotton.vlrgg_mobile.common.http.SourceParsingFailure
import kotlin.test.*

class TeamDetailParserTest {
    private val parser = TeamDetailParser()

    @Test
    fun `parser reads live wrapped Team news and excludes contaminated links`() {
        val source = parser.parse(activeContent())

        assertEquals(
            TeamProfileSource("KIWOOM DRX", "KRX", "South Korea", "https://owcdn.net/img/kiwoom-drx.png"),
            source.profile,
        )
        assertEquals(listOf("698887"), source.upcomingMatches.map(TeamMatchSource::id))
        assertEquals("VCT 26: PAC Stage 2", source.upcomingMatches.single().eventName)
        assertEquals(listOf("675209"), source.recentMatches.map(TeamMatchSource::id))
        assertEquals(listOf("4462"), source.players.map(TeamRosterMemberSource::id))
        assertEquals(listOf("775"), source.staff.map(TeamRosterMemberSource::id))
        assertEquals("https://owcdn.net/img/players/mako.png", source.players.single().imageUrl)
        assertEquals("https://www.vlr.gg/img/base/ph/sil.png", source.staff.single().imageUrl)
        assertEquals(
            listOf("700755/kiwoom-drx-releases-rookie-hermes", "672565/rrq-and-krx-eliminate-dfm"),
            source.news.map { it.reference.value },
        )
        assertEquals(listOf("2026/06/17", "2026/05/10"), source.news.map(TeamNewsSource::publishedDateText))
        assertEquals(listOf("2026-06-17", "2026-05-10"), source.news.map(TeamNewsSource::publishedDate))
    }

    @Test
    fun `parser keeps Team news date text and leaves publishedDate null outside the numeric date form`() {
        listOf("2026/02/30", "2026/6/17", "June 17, 2026x", "1 day ago").forEach { sourceText ->
            val content = activeContent().let { it.copy(newsHtml = it.newsHtml.replace("2026/06/17", sourceText)) }
            val news = parser.parse(content).news.first()

            assertEquals(sourceText, news.publishedDateText)
            assertNull(news.publishedDate, sourceText)
        }
    }

    @Test
    fun `parser excludes a match module contaminating the verified Team news card`() {
        val content = activeContent().copy(
            newsHtml = fixture("active-team-news.html").replace(
                "</div><div class=\"wf-card\">",
                """  <a href="/601/alpha-vs-bravo" class="wf-module-item match-item">
    <div class="match-item-time">5:00 PM</div>
    <div class="match-item-vs"><div class="match-item-vs-team">Alpha</div><div class="match-item-vs-team">Bravo</div></div>
    <div class="match-item-event"><div class="match-item-event-series">Group</div>Stage</div>
  </a>
</div><div class="wf-card">""",
            ),
        )

        val source = parser.parse(content)

        assertEquals(
            listOf("700755/kiwoom-drx-releases-rookie-hermes", "672565/rrq-and-krx-eliminate-dfm"),
            source.news.map { it.reference.value },
        )
    }

    @Test
    fun `parser excludes direct known match anchors without the Team news class`() {
        listOf(
            """<a href="/601/alpha-vs-bravo" class="match-item"><div class="match-item-time">5:00 PM</div><div class="match-item-vs">Alpha vs Bravo</div><div class="match-item-event">Group</div></a>""",
            """<a href="/698887/kiwoom-drx-vs-detonation-focusme" class="wf-card fc-flex m-item"><div class="m-item-event">VCT 26: PAC Stage 2</div><div class="m-item-team">KIWOOM DRX</div><div class="m-item-result">4d 2h</div><div class="m-item-team">DetonatioN FocusMe</div><div class="m-item-date">2026/07/17</div></a>""",
        ).forEach { matchAnchor ->
            val content = activeContent().copy(
                newsHtml = """<html><body><div class="wf-card mod-header"><div class="team-header"></div></div><div class="wf-card">$matchAnchor</div></body></html>""",
            )

            assertTrue(parser.parse(content).news.isEmpty())
        }
    }

    @Test
    fun `parser excludes an overview match module contaminating the verified Team news card`() {
        val content = activeContent().copy(
            newsHtml = fixture("active-team-news.html").replace(
                "</div><div class=\"wf-card\">",
                """  <a href="/698887/kiwoom-drx-vs-detonation-focusme" class="wf-module-item wf-card fc-flex m-item">
    <div class="m-item-event"><div>VCT 26: PAC Stage 2</div>Group Stage · W1</div>
    <div class="m-item-team"><span class="m-item-team-name">KIWOOM DRX</span></div>
    <div class="m-item-result"><span>4d 2h</span></div>
    <div class="m-item-team"><span class="m-item-team-name">DetonatioN FocusMe</span></div>
    <div class="m-item-date"><div>2026/07/17</div>7:00 pm</div>
  </a>
</div><div class="wf-card">""",
            ),
        )

        assertEquals(expectedNewsReferences, parser.parse(content).news.map { it.reference.value })
    }

    @Test
    fun `parser fails closed for malformed trusted absolute Team news hrefs`() {
        listOf(
            "https://www.vlr.gg/not-a-news-reference",
            "http://vlr.gg/not-a-news-reference",
            "//www.vlr.gg/not-a-news-reference",
        ).forEach { malformedHref ->
            val content = activeContent().copy(
                newsHtml = fixture("active-team-news.html")
                    .replace("/700755/kiwoom-drx-releases-rookie-hermes", malformedHref),
            )

            assertFailsWith<SourceParsingFailure> { parser.parse(content) }
        }
    }

    @Test
    fun `parser excludes malformed untrusted Team news contamination`() {
        val content = activeContent().copy(
            newsHtml = fixture("active-team-news.html")
                .replace("https://untrusted.example/700000/private", "https://untrusted.example/not-a-news-reference"),
        )

        assertEquals(expectedNewsReferences, parser.parse(content).news.map { it.reference.value })
    }

    @Test
    fun `parser fails closed for a non-anchor Team news candidate`() {
        val content = activeContent().copy(
            newsHtml = fixture("active-team-news.html").replace(
                "</div><div class=\"wf-card\">",
                """<div class="wf-module-item" href="/700700/drifted-news"><div class="ge-text-light">2026/06/18</div><div>Drifted news</div></div></div><div class="wf-card">""",
            ),
        )

        assertFailsWith<SourceParsingFailure> { parser.parse(content) }
    }

    @Test
    fun `parser fails closed when every Team news candidate is a non-anchor`() {
        val content = activeContent().copy(
            newsHtml = fixture("active-team-news.html")
                .replace("<a class=\"wf-module-item\"", "<div class=\"wf-module-item\"")
                .replace("</a>", "</div>"),
        )

        assertFailsWith<SourceParsingFailure> { parser.parse(content) }
    }

    @Test
    fun `parser accepts sparse team and missing news section as empty optional content`() {
        val source = parser.parse(sparseContent())

        assertEquals(TeamProfileSource("One-Off Team", null, null, null), source.profile)
        assertNull(source.profile.logoUrl)
        assertTrue(source.upcomingMatches.isEmpty())
        assertTrue(source.recentMatches.isEmpty())
        assertTrue(source.players.isEmpty())
        assertTrue(source.staff.isEmpty())
        assertTrue(source.news.isEmpty())
    }

    @Test
    fun `parser ignores missing unsupported or malformed Team image URLs without failing`() {
        listOf(
            "",
            "//",
            "https://",
            "https:///image.png",
            "https://bad host/image.png",
            "http://cdn.example/image.png",
            "data:image/png;base64,abc",
            "javascript:alert(1)",
            "images/image.png",
        )
            .forEach { unsupportedUrl ->
                val source = parser.parse(activeContent().copy(
                    overviewHtml = fixture("active-team-overview.html")
                        .replace("//owcdn.net/img/kiwoom-drx.png", unsupportedUrl)
                        .replace("//owcdn.net/img/players/mako.png", unsupportedUrl)
                        .replace("/img/base/ph/sil.png", unsupportedUrl),
                ))

                assertNull(source.profile.logoUrl)
                assertNull(source.players.single().imageUrl)
                assertNull(source.staff.single().imageUrl)
            }
    }

    @Test
    fun `parser accepts uppercase HTTPS Team image URLs and normalizes their scheme`() {
        val source = parser.parse(activeContent().copy(
            overviewHtml = fixture("active-team-overview.html")
                .replace("//owcdn.net/img/kiwoom-drx.png", "HTTPS://owcdn.net/img/kiwoom-drx.png")
                .replace("//owcdn.net/img/players/mako.png", "HTTPS://owcdn.net/img/players/mako.png")
                .replace("/img/base/ph/sil.png", "HTTPS://www.vlr.gg/img/base/ph/sil.png"),
        ))

        assertEquals("https://owcdn.net/img/kiwoom-drx.png", source.profile.logoUrl)
        assertEquals("https://owcdn.net/img/players/mako.png", source.players.single().imageUrl)
        assertEquals("https://www.vlr.gg/img/base/ph/sil.png", source.staff.single().imageUrl)
    }

    @Test
    fun `parser scopes optional Team images to their Team header and roster item`() {
        val source = parser.parse(activeContent().copy(
            overviewHtml = fixture("active-team-overview.html")
                .replace("<div class=\"team-header-logo\"><img src=\"//owcdn.net/img/kiwoom-drx.png\"></div>", "")
                .replace(
                    "<div class=\"team-summary-container\">",
                    """<div class="team-header-logo"><img src="https://unrelated.example/logo.png"></div>
<div class="team-roster-item-img"><img src="https://unrelated.example/member.png"></div>
<div class="team-summary-container">""",
                )
                .replace("//owcdn.net/img/players/mako.png", ""),
        ))

        assertNull(source.profile.logoUrl)
        assertNull(source.players.single().imageUrl)
        assertEquals("https://www.vlr.gg/img/base/ph/sil.png", source.staff.single().imageUrl)
    }

    @Test
    fun `parser accepts a verified empty Team news container`() {
        val content = sparseContent().copy(
            newsHtml = fixture("sparse-team-news.html").replace("</body>", "<div class=\"wf-card\"></div></body>"),
        )

        assertTrue(parser.parse(content).news.isEmpty())
    }

    @Test
    fun `parser returns empty news for a text-only no-news placeholder card and keeps other fields`() {
        val active = activeContent()
        val source = parser.parse(active.copy(newsHtml = fixture("no-news-team-news.html")))

        assertTrue(source.news.isEmpty())
        assertEquals(parser.parse(active).copy(news = emptyList()), source)
    }

    @Test
    fun `parser does not depend on the no-news placeholder wording`() {
        val content = activeContent().copy(
            newsHtml = fixture("no-news-team-news.html").replace("No related news posts", "관련 뉴스 없음"),
        )

        assertTrue(parser.parse(content).news.isEmpty())
    }

    @Test
    fun `parser fails closed when a placeholder card contains a drifted link`() {
        val content = activeContent().copy(
            newsHtml = fixture("no-news-team-news.html").replace(
                "No related news posts",
                """<a href="/700700/drifted-news" class="news-link">Drifted news</a>""",
            ),
        )

        assertFailsWith<SourceParsingFailure> { parser.parse(content) }
    }

    @Test
    fun `parser preserves the canonical TBD opponent in DOM order`() {
        val source = parser.parse(alternateAttaxRubyTbdContent())

        assertEquals(
            listOf(TeamMatchSource(
                id = "747668",
                eventName = "POKAL 2026",
                eventStage = "Playoffs ⋅ LR2",
                teamName = "ALTERNATE aTTaX Ruby",
                opponentName = "TBD",
                statusText = "1d 6h",
                scheduledAtText = "2026/09/05 12:00 am",
                scheduledDate = "2026-09-05",
                scheduledTime = "00:00",
            )),
            source.upcomingMatches,
        )
    }

    @Test
    fun `parser fails closed for a non-TBD classless opponent span`() {
        val content = alternateAttaxRubyTbdContent().copy(
            overviewHtml = fixture("alternate-attax-ruby-tbd-overview.html").replace(
                ">TBD</span>",
                ">Unconfirmed</span>",
            ),
        )

        assertFailsWith<SourceParsingFailure> { parser.parse(content) }
    }

    @Test
    fun `parser fails closed for malformed canonical match item`() {
        val content = activeContent().copy(
            overviewHtml = fixture("active-team-overview.html")
                .replace("<span class=\"m-item-team-name\">DetonatioN FocusMe</span>", ""),
        )

        assertFailsWith<SourceParsingFailure> { parser.parse(content) }
    }

    @Test
    fun `parser fails closed for every noncanonical selected match candidate`() {
        listOf("/not-a-match/unsafe", "/675208/bad?token=private").forEach { invalidHref ->
            val content = activeContent().copy(
                overviewHtml = fixture("active-team-overview.html")
                    .replace("/698887/kiwoom-drx-vs-detonation-focusme", invalidHref),
            )

            assertFailsWith<SourceParsingFailure> { parser.parse(content) }
        }
    }

    @Test
    fun `parser fails closed when an observed match section drifts from supported candidates`() {
        val content = activeContent().copy(
            overviewHtml = fixture("active-team-overview.html")
                .replace("class=\"wf-card fc-flex m-item\"", "class=\"wf-card fc-flex team-match\""),
        )

        assertFailsWith<SourceParsingFailure> { parser.parse(content) }
    }

    @Test
    fun `parser fails closed for a non-anchor match candidate in an observed section`() {
        val content = activeContent().copy(
            overviewHtml = fixture("active-team-overview.html").replace(
                "<h2 class=\"wf-label mod-large\">Upcoming matches</h2><div>",
                """<h2 class="wf-label mod-large">Upcoming matches</h2><div><div class="m-item"><div class="m-item-team">Unexpected</div></div>""",
            ),
        )

        assertFailsWith<SourceParsingFailure> { parser.parse(content) }
    }

    @Test
    fun `parser fails closed for malformed player candidate in an observed roster section`() {
        val content = activeContent().copy(
            overviewHtml = fixture("active-team-overview.html")
                .replace("/player/4462/mako", "/player/4462/"),
        )

        assertFailsWith<SourceParsingFailure> { parser.parse(content) }
    }

    @Test
    fun `parser fails closed for a noncanonical selected roster candidate`() {
        val content = activeContent().copy(
            overviewHtml = fixture("active-team-overview.html")
                .replace("/player/4462/mako", "/player/not-an-id/unsafe"),
        )

        assertFailsWith<SourceParsingFailure> { parser.parse(content) }
    }

    @Test
    fun `parser fails closed for malformed Team news item in its verified container`() {
        val content = activeContent().copy(
            newsHtml = fixture("active-team-news.html")
                .replace("title=\"Kiwoom DRX releases rookie Hermes\"", "")
                .replace(">Kiwoom DRX releases rookie Hermes</div>", "></div>"),
        )

        assertFailsWith<SourceParsingFailure> { parser.parse(content) }
    }

    @Test
    fun `parser fails closed for malformed Team news href in its verified container`() {
        val content = activeContent().copy(
            newsHtml = fixture("active-team-news.html")
                .replace("/700755/kiwoom-drx-releases-rookie-hermes", "/not-a-news-reference"),
        )

        assertFailsWith<SourceParsingFailure> { parser.parse(content) }
    }

    @Test
    fun `parser fails closed when the observed Team news container drifts`() {
        val content = activeContent().copy(
            newsHtml = fixture("active-team-news.html")
                .replaceFirst("class=\"wf-card\">\n<a", "class=\"team-news-card\">\n<a"),
        )

        assertFailsWith<SourceParsingFailure> { parser.parse(content) }
    }

    @Test
    fun `parser fails closed when the live Team news header card drifts`() {
        val content = activeContent().copy(
            newsHtml = fixture("active-team-news.html")
                .replaceFirst("class=\"wf-card mod-header\"", "class=\"team-header-card\""),
        )

        assertFailsWith<SourceParsingFailure> { parser.parse(content) }
    }

    @Test
    fun `parser wraps missing required team header as a parsing failure`() {
        assertFailsWith<SourceParsingFailure> {
            parser.parse(activeContent().copy(overviewHtml = "<html><body>not a team page</body></html>"))
        }
    }

    @Test
    fun `parser reads the in-progress Upcoming row measured on vlr gg as LIVE status text`() {
        val source = parser.parse(activeContent().copy(overviewHtml = fixture("live-team-overview.html")))

        val live = source.upcomingMatches.single()
        assertEquals("698887", live.id)
        assertEquals("LIVE", live.statusText)
        assertEquals("0 : 2", source.recentMatches.single().statusText)
    }

    @Test
    fun `parser structures the Team match date and time and keeps scheduledAtText`() {
        val source = parser.parse(activeContent())

        val upcoming = source.upcomingMatches.single()
        assertEquals("2026/07/17 7:00 pm", upcoming.scheduledAtText)
        assertEquals("2026-07-17", upcoming.scheduledDate)
        assertEquals("19:00", upcoming.scheduledTime)
        val recent = source.recentMatches.single()
        assertEquals("2026/05/30 1:00 am", recent.scheduledAtText)
        assertEquals("2026-05-30", recent.scheduledDate)
        assertEquals("01:00", recent.scheduledTime)
    }

    @Test
    fun `parser leaves only scheduledTime null when the source has no time part`() {
        val match = upcomingWithDateCell("<div>2026/07/17</div>")

        assertEquals("2026/07/17", match.scheduledAtText)
        assertEquals("2026-07-17", match.scheduledDate)
        assertNull(match.scheduledTime)
    }

    @Test
    fun `parser leaves both schedule values null when the date is not a strict numeric date`() {
        listOf("2026-07-17", "2026/7/17", "Jul 17").forEach { dateText ->
            val match = upcomingWithDateCell("<div>$dateText</div>7:00 pm")

            assertEquals("$dateText 7:00 pm", match.scheduledAtText, dateText)
            assertNull(match.scheduledDate, dateText)
            assertNull(match.scheduledTime, dateText)
        }
    }

    @Test
    fun `parser leaves both schedule values null for a date that does not exist`() {
        val match = upcomingWithDateCell("<div>2026/02/30</div>7:00 pm")

        assertEquals("2026/02/30 7:00 pm", match.scheduledAtText)
        assertNull(match.scheduledDate)
        assertNull(match.scheduledTime)
    }

    @Test
    fun `parser leaves both schedule values null when a present time part is unreadable`() {
        listOf("TBD", "19:00", "13:00 pm").forEach { timeText ->
            val match = upcomingWithDateCell("<div>2026/07/17</div>$timeText")

            assertEquals("2026/07/17 $timeText", match.scheduledAtText, timeText)
            assertNull(match.scheduledDate, timeText)
            assertNull(match.scheduledTime, timeText)
        }
    }

    @Test
    fun `parser treats text in other children of the date cell as the time part`() {
        listOf("<span>TBD</span>", "<span>19:00</span>", "7:00 pm <span>TBD</span>").forEach { timeHtml ->
            val match = upcomingWithDateCell("<div>2026/07/17</div>$timeHtml")

            assertNull(match.scheduledDate, timeHtml)
            assertNull(match.scheduledTime, timeHtml)
        }
        assertEquals("2026/07/17 TBD", upcomingWithDateCell("<div>2026/07/17</div><span>TBD</span>").scheduledAtText)

        listOf("<span>7:00 pm</span>", "7:00 <span>pm</span>").forEach { timeHtml ->
            val match = upcomingWithDateCell("<div>2026/07/17</div>$timeHtml")

            assertEquals("2026-07-17", match.scheduledDate, timeHtml)
            assertEquals("19:00", match.scheduledTime, timeHtml)
        }
    }

    @Test
    fun `parser leaves only scheduledTime null when other children of the date cell are empty`() {
        val match = upcomingWithDateCell("<div>2026/07/17</div><span> </span>")

        assertEquals("2026-07-17", match.scheduledDate)
        assertNull(match.scheduledTime)
    }

    @Test
    fun `parser leaves both schedule values null when the date cell has no date child`() {
        val match = upcomingWithDateCell("2026/07/17 7:00 pm")

        assertEquals("2026/07/17 7:00 pm", match.scheduledAtText)
        assertNull(match.scheduledDate)
        assertNull(match.scheduledTime)
    }

    private fun upcomingWithDateCell(cellHtml: String): TeamMatchSource {
        val sourceCell = "<div class=\"m-item-date\"><div>2026/07/17</div>7:00 pm</div>"
        val overview = fixture("active-team-overview.html")
        assertTrue(overview.contains(sourceCell))
        val content = activeContent().copy(
            overviewHtml = overview.replaceFirst(sourceCell, "<div class=\"m-item-date\">$cellHtml</div>"),
        )
        return parser.parse(content).upcomingMatches.single()
    }

    private fun activeContent() = TeamDetailUpstreamContent(
        overviewHtml = fixture("active-team-overview.html"),
        newsHtml = fixture("active-team-news.html"),
    )

    private fun sparseContent() = TeamDetailUpstreamContent(
        overviewHtml = fixture("sparse-team-overview.html"),
        newsHtml = fixture("sparse-team-news.html"),
    )

    private fun alternateAttaxRubyTbdContent() = TeamDetailUpstreamContent(
        overviewHtml = fixture("alternate-attax-ruby-tbd-overview.html"),
        newsHtml = fixture("sparse-team-news.html"),
    )

    private fun fixture(name: String): String = checkNotNull(
        javaClass.classLoader.getResource("fixtures/teams/$name"),
    ).readText()

    private companion object {
        val expectedNewsReferences = listOf(
            "700755/kiwoom-drx-releases-rookie-hermes",
            "672565/rrq-and-krx-eliminate-dfm",
        )
    }
}
