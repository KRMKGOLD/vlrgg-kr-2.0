package kr.co.cotton.vlrgg_mobile.feature.news

import io.ktor.serialization.kotlinx.json.DefaultJson
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlin.test.Test
import kotlin.test.assertEquals

class NewsMapperTest {

    @Test
    fun `list items serialize publishedDate next to the source text and keep a null key`() {
        val response = NewsMapper().toListResponse(
            page = 1,
            source = NewsListSource(
                articles = listOf(
                    NewsSummarySource(newsReference("1", "dated"), "Dated", "author", "July 13, 2026", "2026-07-13"),
                    NewsSummarySource(newsReference("2", "undated"), "Undated", "author", "16 hours ago", null),
                ),
                nextPage = null,
            ),
        )

        val items = DefaultJson.encodeToJsonElement(NewsListResponse.serializer(), response)
            .jsonObject.getValue("items").jsonArray
            .map { it.jsonObject }

        assertEquals(JsonPrimitive("July 13, 2026"), items[0]["publishedAt"])
        assertEquals(JsonPrimitive("2026-07-13"), items[0]["publishedDate"])
        assertEquals(JsonPrimitive("16 hours ago"), items[1]["publishedAt"])
        assertEquals(JsonNull, items[1]["publishedDate"])
    }

    @Test
    fun `mapper maps every source link kind and exposes only routable references`() {
        val sourceKinds = NewsLinkKindSource.entries
        val response = NewsMapper().toArticleResponse(
            NewsArticleSource(
                reference = newsReference("111", "link-kinds"),
                title = "Link kinds",
                author = "author",
                publishedAt = "July 14, 2026",
                publishedAtUtc = "2026-07-14T03:00:00Z",
                blocks = listOf(
                    NewsParagraphSourceBlock(
                        sourceKinds.map { kind ->
                            NewsLinkSourceInline(
                                label = kind.name,
                                kind = kind,
                                reference = "1/${kind.name.lowercase()}",
                            )
                        },
                    ),
                ),
            ),
        )

        val links = ((response.blocks.single() as NewsParagraphBlockResponse).content)
            .filterIsInstance<NewsLinkInlineResponse>()

        assertEquals("July 14, 2026", response.publishedAt)
        assertEquals("2026-07-14T03:00:00Z", response.publishedAtUtc)
        assertEquals(NewsLinkKind.entries, links.map(NewsLinkInlineResponse::kind))
        assertEquals(
            listOf("1/team", "1/player", null, null, null, null),
            links.map(NewsLinkInlineResponse::reference),
        )
    }
}
