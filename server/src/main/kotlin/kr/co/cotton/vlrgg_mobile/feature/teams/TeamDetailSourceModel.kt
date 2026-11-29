package kr.co.cotton.vlrgg_mobile.feature.teams

import kr.co.cotton.vlrgg_mobile.common.scraping.NewsReference

/** Raw, feature-internal material returned by the Team overview and news pages. */
internal data class TeamDetailUpstreamContent(
    val overviewHtml: String,
    val newsHtml: String,
)

/** Server-internal representation of VLR.GG's Team pages. It is never serialized. */
internal data class TeamDetailSource(
    val profile: TeamProfileSource,
    val upcomingMatches: List<TeamMatchSource>,
    val recentMatches: List<TeamMatchSource>,
    val players: List<TeamRosterMemberSource>,
    val staff: List<TeamRosterMemberSource>,
    val news: List<TeamNewsSource>,
)

internal data class TeamProfileSource(
    val name: String,
    val tag: String?,
    val country: String?,
    val logoUrl: String? = null,
)

internal data class TeamMatchSource(
    val id: String,
    val eventName: String?,
    val eventStage: String?,
    val teamName: String,
    val opponentName: String,
    val statusText: String?,
    val scheduledAtText: String?,
    val scheduledDate: String?,
    val scheduledTime: String?,
)

internal data class TeamRosterMemberSource(
    val id: String,
    val handle: String,
    val realName: String?,
    val roleLabels: List<String>,
    val imageUrl: String? = null,
)

internal data class TeamNewsSource(
    val reference: NewsReference,
    val title: String,
    val publishedDateText: String?,
    val publishedDate: String?,
)
