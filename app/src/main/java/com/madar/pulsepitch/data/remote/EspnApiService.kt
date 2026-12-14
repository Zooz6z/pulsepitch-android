package com.madar.pulsepitch.data.remote

import com.madar.pulsepitch.data.model.*
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.android.Android
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

class EspnApiService(
    private val workerBaseUrlProvider: () -> String = { "" }
) {
    private val jsonConfig = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    private val client = HttpClient(Android) {
        install(ContentNegotiation) {
            json(jsonConfig)
        }
        engine {
            connectTimeout = 12_000
            socketTimeout = 15_000
        }
    }

    private fun buildScoreboardUrl(leagueSlug: String, dateYyyymmdd: String): String {
        val worker = workerBaseUrlProvider().trim().trimEnd('/')
        return if (worker.isNotEmpty()) {
            "$worker/?type=scoreboard&league=$leagueSlug&dates=$dateYyyymmdd"
        } else {
            "https://site.api.espn.com/apis/site/v2/sports/soccer/$leagueSlug/scoreboard?dates=$dateYyyymmdd&limit=100"
        }
    }

    private fun buildSummaryUrl(leagueSlug: String, eventId: String): String {
        val worker = workerBaseUrlProvider().trim().trimEnd('/')
        return if (worker.isNotEmpty()) {
            "$worker/?type=summary&league=$leagueSlug&event=$eventId"
        } else {
            "https://site.api.espn.com/apis/site/v2/sports/soccer/$leagueSlug/summary?event=$eventId"
        }
    }

    private fun buildStandingsUrl(leagueSlug: String): String {
        val worker = workerBaseUrlProvider().trim().trimEnd('/')
        return if (worker.isNotEmpty()) {
            "$worker/?type=standings&league=$leagueSlug"
        } else {
            "https://site.api.espn.com/apis/v2/sports/soccer/$leagueSlug/standings"
        }
    }

    suspend fun fetchScoreboard(leagueSlug: String, dateYyyymmdd: String): List<LiveMatch> {
        val dto: EspnScoreboardDto = client.get(buildScoreboardUrl(leagueSlug, dateYyyymmdd)).body()
        val fallbackLeagueName = dto.leagues.firstOrNull()?.name?.ifBlank { leagueSlug } ?: leagueSlug

        return dto.events.mapNotNull { ev ->
            val comp = ev.competitions.firstOrNull() ?: return@mapNotNull null
            val homeRaw = comp.competitors.firstOrNull { it.homeAway == "home" } ?: comp.competitors.getOrNull(0) ?: return@mapNotNull null
            val awayRaw = comp.competitors.firstOrNull { it.homeAway == "away" } ?: comp.competitors.getOrNull(1) ?: return@mapNotNull null

            val status = comp.status ?: ev.status ?: EspnStatusDto()
            val matchState = when (status.type.state.lowercase()) {
                "in" -> MatchState.LIVE
                "post" -> MatchState.FINISHED
                else -> MatchState.UPCOMING
            }
            val shortDetail = status.type.shortDetail.ifBlank { status.displayClock }
            val minute = Regex("(\\d+)").find(status.displayClock.ifBlank { shortDetail })?.groupValues?.get(1)?.toIntOrNull() ?: 0
            val slug = ev.league?.slug?.ifBlank { null } ?: if (leagueSlug == "all") "eng.1" else leagueSlug

            LiveMatch(
                id = ev.id,
                leagueSlug = slug,
                leagueName = ev.league?.name?.ifBlank { fallbackLeagueName } ?: fallbackLeagueName,
                state = matchState,
                statusDetail = shortDetail,
                isHalfTime = shortDetail.contains("HT", ignoreCase = true) || shortDetail.contains("Half", ignoreCase = true),
                clockMinute = minute,
                kickoffIso = ev.date,
                venue = comp.venue?.fullName ?: "",
                city = comp.venue?.address?.city ?: "",
                broadcast = comp.broadcasts.firstOrNull()?.names?.firstOrNull() ?: "",
                attendance = comp.attendance,
                home = TeamInfo(
                    id = homeRaw.team.id.ifBlank { homeRaw.id },
                    name = homeRaw.team.shortDisplayName.ifBlank { homeRaw.team.displayName },
                    shortName = homeRaw.team.abbreviation.ifBlank { "HOM" },
                    logoUrl = homeRaw.team.logo.ifBlank { homeRaw.team.logos.firstOrNull()?.href ?: "" },
                    score = homeRaw.score.toIntOrNull() ?: 0,
                    colorHex = homeRaw.team.color.ifBlank { "00B87C" }
                ),
                away = TeamInfo(
                    id = awayRaw.team.id.ifBlank { awayRaw.id },
                    name = awayRaw.team.shortDisplayName.ifBlank { awayRaw.team.displayName },
                    shortName = awayRaw.team.abbreviation.ifBlank { "AWY" },
                    logoUrl = awayRaw.team.logo.ifBlank { awayRaw.team.logos.firstOrNull()?.href ?: "" },
                    score = awayRaw.score.toIntOrNull() ?: 0,
                    colorHex = awayRaw.team.color.ifBlank { "0EA5E9" }
                )
            )
        }
    }

    suspend fun fetchMatchSummary(match: LiveMatch): MatchDetailBundle {
        val dto: EspnSummaryDto = client.get(buildSummaryUrl(match.leagueSlug, match.id)).body()

        val events = if (dto.keyEvents.isNotEmpty()) {
            dto.keyEvents.map { ev ->
                val t = ev.type?.text?.lowercase() ?: ""
                val kind = when {
                    ev.scoringPlay || t.contains("goal") -> EventKind.GOAL
                    t.contains("red") -> EventKind.RED
                    t.contains("yellow") -> EventKind.YELLOW
                    t.contains("sub") -> EventKind.SUB
                    else -> EventKind.INFO
                }
                val isHome = ev.team?.id == match.home.id
                MatchTimelineEvent(
                    minute = ev.clock?.displayValue ?: "",
                    kind = kind,
                    isHome = isHome,
                    playerName = ev.participants.firstOrNull()?.athlete?.displayName
                        ?: ev.team?.displayName ?: "",
                    detail = ev.text.ifBlank { ev.type?.text ?: "" }
                )
            }
        } else {
            dto.commentary.take(25).map { c ->
                MatchTimelineEvent(
                    minute = c.time?.displayValue ?: "",
                    kind = EventKind.INFO,
                    isHome = true,
                    playerName = "",
                    detail = c.text
                )
            }
        }

        val stats = mutableListOf<MatchStatRow>()
        val boxTeams = dto.boxscore?.teams.orEmpty()
        if (boxTeams.size >= 2) {
            val hStats = boxTeams[0].statistics.associateBy { it.name }
            val aStats = boxTeams[1].statistics.associateBy { it.name }
            val mapped = listOf(
                Triple("possessionPct", "الاستحواذ", "Possession"),
                Triple("totalShots", "إجمالي التسديدات", "Total Shots"),
                Triple("shotsOnTarget", "تسديدات على المرمى", "Shots on Target"),
                Triple("wonCorners", "الركنيات", "Corners"),
                Triple("foulsCommitted", "الأخطاء", "Fouls"),
                Triple("yellowCards", "بطاقات صفراء", "Yellow Cards"),
                Triple("redCards", "بطاقات حمراء", "Red Cards")
            )
            for ((key, ar, en) in mapped) {
                val h = hStats[key]
                val a = aStats[key]
                if (h != null && a != null) {
                    stats += MatchStatRow(
                        labelAr = ar,
                        labelEn = en,
                        homeDisplay = h.displayValue,
                        awayDisplay = a.displayValue,
                        homeValue = h.displayValue.replace("%", "").toFloatOrNull() ?: 0f,
                        awayValue = a.displayValue.replace("%", "").toFloatOrNull() ?: 0f
                    )
                }
            }
        }

        val lineups = dto.rosters.map { r ->
            val all = r.roster.map { p ->
                LineupPlayer(
                    jersey = p.jersey.ifBlank { "-" },
                    name = p.athlete?.displayName ?: "",
                    position = p.position?.abbreviation ?: "",
                    isStarter = p.starter
                )
            }
            TeamLineup(
                teamName = r.team.displayName,
                starters = all.filter { it.isStarter },
                substitutes = all.filterNot { it.isStarter }
            )
        }

        return MatchDetailBundle(events = events, stats = stats, lineups = lineups)
    }

    suspend fun fetchStandings(leagueSlug: String): Pair<String, List<StandingRow>> {
        val dto: EspnStandingsResponseDto = client.get(buildStandingsUrl(leagueSlug)).body()
        val group = dto.children.firstOrNull()?.standings ?: return "" to emptyList()
        val rows = group.entries.mapIndexed { idx, entry ->
            val map = entry.stats.associateBy { it.name }
            StandingRow(
                rank = map["rank"]?.displayValue ?: (idx + 1).toString(),
                teamName = entry.team.shortDisplayName.ifBlank { entry.team.displayName },
                teamShort = entry.team.abbreviation.ifBlank { "FC" },
                logoUrl = entry.team.logos.firstOrNull()?.href ?: entry.team.logo,
                zoneColorHex = entry.note?.color ?: "",
                played = map["gamesPlayed"]?.displayValue ?: "0",
                wins = map["wins"]?.displayValue ?: "0",
                draws = map["ties"]?.displayValue ?: "0",
                losses = map["losses"]?.displayValue ?: "0",
                goalDiff = map["pointDifferential"]?.displayValue ?: "0",
                points = map["points"]?.displayValue ?: "0"
            )
        }
        return group.seasonDisplayName to rows
    }
}
