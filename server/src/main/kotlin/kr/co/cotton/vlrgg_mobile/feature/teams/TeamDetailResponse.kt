package kr.co.cotton.vlrgg_mobile.feature.teams

import kotlinx.serialization.Serializable

/** Version 1 app-facing Team Detail contract. IDs are strings for stable navigation. */
@Serializable
internal data class TeamDetailResponse(
    val id: String,
    val name: String,
    val tag: String?,
    val country: String?,
    val logoUrl: String? = null,
    val upcomingMatches: List<TeamMatchResponse>,
    val recentMatches: List<TeamMatchResponse>,
    val players: List<TeamRosterMemberResponse>,
    val staff: List<TeamRosterMemberResponse>,
    val news: List<TeamNewsResponse>,
)

@Serializable
internal data class TeamMatchResponse(
    val id: String,
    val eventName: String?,
    val eventStage: String?,
    val teamName: String,
    val opponentName: String,
    val statusText: String?,
    val scheduledAtText: String?,
    /** ISO-8601 local date of [scheduledAtText] in VLR.GG's display time zone; not an instant. */
    val scheduledDate: String? = null,
    /** ISO-8601 local time (`HH:mm`) of [scheduledAtText]; null alone only when the source has no time. */
    val scheduledTime: String? = null,
)

@Serializable
internal data class TeamRosterMemberResponse(
    val id: String,
    val handle: String,
    val realName: String?,
    val roleLabels: List<String>,
    val imageUrl: String? = null,
)

@Serializable
internal data class TeamNewsResponse(
    /** Canonical News reference, directly usable as /api/v1/news/{reference}. */
    val reference: String,
    val title: String,
    val publishedDateText: String?,
    /** ISO-8601 local date of [publishedDateText] in VLR.GG's display time zone; not an instant. */
    val publishedDate: String? = null,
)
