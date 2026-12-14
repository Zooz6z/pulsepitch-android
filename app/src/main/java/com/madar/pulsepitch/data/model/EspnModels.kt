package com.madar.pulsepitch.data.model

import kotlinx.serialization.Serializable

data class LeagueFilter(
    val slug: String,
    val nameAr: String,
    val nameEn: String,
    val supportsStandings: Boolean = true
)

val SUPPORTED_LEAGUES = listOf(
    LeagueFilter("all", "كل البطولات", "All Leagues", false),
    LeagueFilter("egy.1", "الدوري المصري", "Egyptian PL", true),
    LeagueFilter("caf.champions", "أبطال أفريقيا", "CAF Champions", true),
    LeagueFilter("ksa.1", "روشن السعودي", "Saudi Pro League", true),
    LeagueFilter("uefa.champions", "أبطال أوروبا", "Champions League", true),
    LeagueFilter("eng.1", "الإنجليزي", "Premier League", true),
    LeagueFilter("esp.1", "الإسباني", "LaLiga", true),
    LeagueFilter("ita.1", "الإيطالي", "Serie A", true),
    LeagueFilter("ger.1", "الألماني", "Bundesliga", true),
    LeagueFilter("fra.1", "الفرنسي", "Ligue 1", true)
)

// --- Domain Models ---
enum class MatchState { LIVE, UPCOMING, FINISHED }

data class TeamInfo(
    val id: String,
    val name: String,
    val shortName: String,
    val logoUrl: String,
    val score: Int,
    val colorHex: String
)

data class LiveMatch(
    val id: String,
    val leagueSlug: String,
    val leagueName: String,
    val state: MatchState,
    val statusDetail: String,
    val isHalfTime: Boolean,
    val clockMinute: Int,
    val kickoffIso: String,
    val venue: String,
    val city: String,
    val broadcast: String,
    val attendance: Int,
    val home: TeamInfo,
    val away: TeamInfo
)

enum class EventKind { GOAL, YELLOW, RED, SUB, INFO }

data class MatchTimelineEvent(
    val minute: String,
    val kind: EventKind,
    val isHome: Boolean,
    val playerName: String,
    val detail: String
)

data class MatchStatRow(
    val labelAr: String,
    val labelEn: String,
    val homeDisplay: String,
    val awayDisplay: String,
    val homeValue: Float,
    val awayValue: Float
)

data class LineupPlayer(
    val jersey: String,
    val name: String,
    val position: String,
    val isStarter: Boolean
)

data class TeamLineup(
    val teamName: String,
    val starters: List<LineupPlayer>,
    val substitutes: List<LineupPlayer>
)

data class MatchDetailBundle(
    val events: List<MatchTimelineEvent> = emptyList(),
    val stats: List<MatchStatRow> = emptyList(),
    val lineups: List<TeamLineup> = emptyList(),
    val error: String? = null
)

data class StandingRow(
    val rank: String,
    val teamName: String,
    val teamShort: String,
    val logoUrl: String,
    val zoneColorHex: String,
    val played: String,
    val wins: String,
    val draws: String,
    val losses: String,
    val goalDiff: String,
    val points: String
)

// --- Raw ESPN DTOs (ignoreUnknownKeys = true) ---
@Serializable
data class EspnScoreboardDto(
    val leagues: List<EspnLeagueDto> = emptyList(),
    val events: List<EspnEventDto> = emptyList()
)

@Serializable
data class EspnLeagueDto(
    val name: String = "",
    val slug: String = ""
)

@Serializable
data class EspnEventDto(
    val id: String = "",
    val date: String = "",
    val league: EspnLeagueDto? = null,
    val competitions: List<EspnCompetitionDto> = emptyList(),
    val status: EspnStatusDto? = null
)

@Serializable
data class EspnCompetitionDto(
    val competitors: List<EspnCompetitorDto> = emptyList(),
    val status: EspnStatusDto? = null,
    val venue: EspnVenueDto? = null,
    val broadcasts: List<EspnBroadcastDto> = emptyList(),
    val attendance: Int = 0
)

@Serializable
data class EspnCompetitorDto(
    val id: String = "",
    val homeAway: String = "",
    val score: String = "0",
    val team: EspnTeamDto = EspnTeamDto()
)

@Serializable
data class EspnTeamDto(
    val id: String = "",
    val displayName: String = "",
    val shortDisplayName: String = "",
    val abbreviation: String = "",
    val color: String = "",
    val logo: String = "",
    val logos: List<EspnLogoDto> = emptyList()
)

@Serializable
data class EspnLogoDto(val href: String = "")

@Serializable
data class EspnStatusDto(
    val displayClock: String = "",
    val type: EspnStatusTypeDto = EspnStatusTypeDto()
)

@Serializable
data class EspnStatusTypeDto(
    val state: String = "pre",
    val shortDetail: String = ""
)

@Serializable
data class EspnVenueDto(
    val fullName: String = "",
    val address: EspnAddressDto? = null
)

@Serializable
data class EspnAddressDto(val city: String = "")

@Serializable
data class EspnBroadcastDto(val names: List<String> = emptyList())

// Summary DTOs
@Serializable
data class EspnSummaryDto(
    val keyEvents: List<EspnKeyEventDto> = emptyList(),
    val commentary: List<EspnCommentaryDto> = emptyList(),
    val boxscore: EspnBoxscoreDto? = null,
    val rosters: List<EspnRosterDto> = emptyList()
)

@Serializable
data class EspnKeyEventDto(
    val text: String = "",
    val scoringPlay: Boolean = false,
    val clock: EspnClockDto? = null,
    val type: EspnTextDto? = null,
    val team: EspnTeamDto? = null,
    val participants: List<EspnParticipantDto> = emptyList()
)

@Serializable
data class EspnCommentaryDto(
    val text: String = "",
    val time: EspnClockDto? = null
)

@Serializable
data class EspnClockDto(val displayValue: String = "")

@Serializable
data class EspnTextDto(val text: String = "")

@Serializable
data class EspnParticipantDto(val athlete: EspnAthleteDto? = null)

@Serializable
data class EspnAthleteDto(val displayName: String = "")

@Serializable
data class EspnBoxscoreDto(val teams: List<EspnBoxTeamDto> = emptyList())

@Serializable
data class EspnBoxTeamDto(val statistics: List<EspnStatItemDto> = emptyList())

@Serializable
data class EspnStatItemDto(
    val name: String = "",
    val label: String = "",
    val displayValue: String = ""
)

@Serializable
data class EspnRosterDto(
    val team: EspnTeamDto = EspnTeamDto(),
    val roster: List<EspnRosterEntryDto> = emptyList()
)

@Serializable
data class EspnRosterEntryDto(
    val starter: Boolean = false,
    val jersey: String = "-",
    val athlete: EspnAthleteDto? = null,
    val position: EspnPositionDto? = null
)

@Serializable
data class EspnPositionDto(val abbreviation: String = "")

// Standings DTOs
@Serializable
data class EspnStandingsResponseDto(
    val children: List<EspnStandingsChildDto> = emptyList()
)

@Serializable
data class EspnStandingsChildDto(
    val standings: EspnStandingsGroupDto? = null
)

@Serializable
data class EspnStandingsGroupDto(
    val seasonDisplayName: String = "",
    val entries: List<EspnStandingEntryDto> = emptyList()
)

@Serializable
data class EspnStandingEntryDto(
    val team: EspnTeamDto = EspnTeamDto(),
    val note: EspnNoteDto? = null,
    val stats: List<EspnStandingStatDto> = emptyList()
)

@Serializable
data class EspnNoteDto(val color: String = "")

@Serializable
data class EspnStandingStatDto(
    val name: String = "",
    val displayValue: String = "0"
)
