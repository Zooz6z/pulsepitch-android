package com.madar.pulsepitch.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.madar.pulsepitch.data.model.*
import com.madar.pulsepitch.data.remote.EspnApiService
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter

data class GoalBannerEvent(
    val title: String,
    val scoreLine: String,
    val timestamp: Long = System.currentTimeMillis()
)

data class PulsePitchUiState(
    val isArabic: Boolean = true,
    val darkTheme: Boolean = false,
    val hapticEnabled: Boolean = true,
    val pollIntervalSec: Int = 10,
    val pollCountdownSec: Int = 10,
    val workerBaseUrl: String = "",
    val selectedDateOffset: Int = 0,
    val selectedLeagueSlug: String = "all",
    val liveOnly: Boolean = false,
    val searchQuery: String = "",
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val latencyMs: Long? = null,
    val matches: List<LiveMatch> = emptyList(),
    val liveClocks: Map<String, Pair<Int, Int>> = emptyMap(), // matchId -> (min, sec)
    val activeMatch: LiveMatch? = null,
    val matchDetail: MatchDetailBundle = MatchDetailBundle(),
    val matchDetailLoading: Boolean = false,
    val standingsLeagueSlug: String = "egy.1",
    val standingsSeason: String = "",
    val standings: List<StandingRow> = emptyList(),
    val standingsLoading: Boolean = false,
    val goalBanner: GoalBannerEvent? = null
)

class MatchesViewModel : ViewModel() {
    private val _ui = MutableStateFlow(PulsePitchUiState())
    val ui: StateFlow<PulsePitchUiState> = _ui.asStateFlow()

    private val api = EspnApiService(workerBaseUrlProvider = { _ui.value.workerBaseUrl })
    private val previousScores = mutableMapOf<String, Pair<Int, Int>>()
    private val espnDateFmt = DateTimeFormatter.ofPattern("yyyyMMdd")

    init {
        refreshMatches(silent = false)
        startSecondTicker()
    }

    private fun startSecondTicker() {
        viewModelScope.launch {
            while (isActive) {
                delay(1_000L)
                val current = _ui.value
                // 1. Tick every live match clock locally second-by-second
                val updatedClocks = current.liveClocks.toMutableMap()
                for (m in current.matches) {
                    if (m.state == MatchState.LIVE && !m.isHalfTime) {
                        val (min, sec) = updatedClocks[m.id] ?: (m.clockMinute to 0)
                        updatedClocks[m.id] = if (sec >= 59) (min + 1 to 0) else (min to sec + 1)
                    }
                }

                // 2. Countdown to next ESPN live sync
                val nextCount = if (current.pollIntervalSec <= 0) 0 else current.pollCountdownSec - 1
                val shouldFetch = current.pollIntervalSec > 0 && nextCount <= 0

                _ui.update {
                    it.copy(
                        liveClocks = updatedClocks,
                        pollCountdownSec = if (shouldFetch) current.pollIntervalSec else nextCount
                    )
                }

                if (shouldFetch) {
                    refreshMatches(silent = true)
                }
            }
        }
    }

    fun refreshMatches(silent: Boolean = false) {
        viewModelScope.launch {
            if (!silent) _ui.update { it.copy(isLoading = true, errorMessage = null) }
            val stateSnap = _ui.value
            val dateStr = LocalDate.now().plusDays(stateSnap.selectedDateOffset.toLong()).format(espnDateFmt)
            val t0 = System.currentTimeMillis()
            try {
                val fetched = api.fetchScoreboard(stateSnap.selectedLeagueSlug, dateStr)
                val latency = System.currentTimeMillis() - t0
                detectGoals(fetched)
                syncClocks(fetched)
                _ui.update {
                    it.copy(
                        matches = fetched,
                        isLoading = false,
                        errorMessage = null,
                        latencyMs = latency,
                        pollCountdownSec = it.pollIntervalSec
                    )
                }
            } catch (e: Exception) {
                _ui.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = e.localizedMessage ?: "Network error"
                    )
                }
            }
        }
    }

    private fun detectGoals(matches: List<LiveMatch>) {
        val ar = _ui.value.isArabic
        for (m in matches) {
            val prev = previousScores[m.id]
            if (prev != null && m.state == MatchState.LIVE) {
                if (m.home.score > prev.first || m.away.score > prev.second) {
                    val scorer = if (m.home.score > prev.first) m.home.name else m.away.name
                    val banner = GoalBannerEvent(
                        title = if (ar) "جووول! $scorer ⚽" else "GOAL! $scorer ⚽",
                        scoreLine = "${m.home.name} ${m.home.score} - ${m.away.score} ${m.away.name}"
                    )
                    _ui.update { it.copy(goalBanner = banner) }
                    viewModelScope.launch {
                        delay(4_500L)
                        _ui.update { st -> if (st.goalBanner?.timestamp == banner.timestamp) st.copy(goalBanner = null) else st }
                    }
                }
            }
            previousScores[m.id] = m.home.score to m.away.score
        }
    }

    private fun syncClocks(matches: List<LiveMatch>) {
        val current = _ui.value.liveClocks.toMutableMap()
        for (m in matches) {
            if (m.state == MatchState.LIVE && !m.isHalfTime) {
                val existing = current[m.id]
                if (existing == null || existing.first != m.clockMinute) {
                    current[m.id] = m.clockMinute to (existing?.second ?: 0)
                }
            }
        }
        _ui.update { it.copy(liveClocks = current) }
    }

    fun selectDateOffset(offset: Int) {
        _ui.update { it.copy(selectedDateOffset = offset) }
        refreshMatches(silent = false)
    }

    fun selectLeague(slug: String) {
        _ui.update { it.copy(selectedLeagueSlug = slug) }
        refreshMatches(silent = false)
    }

    fun toggleLiveOnly() = _ui.update { it.copy(liveOnly = !it.liveOnly) }
    fun updateSearch(q: String) = _ui.update { it.copy(searchQuery = q) }
    fun toggleTheme() = _ui.update { it.copy(darkTheme = !it.darkTheme) }
    fun toggleLanguage() = _ui.update { it.copy(isArabic = !it.isArabic) }
    fun toggleHaptics() = _ui.update { it.copy(hapticEnabled = !it.hapticEnabled) }
    fun setPollInterval(sec: Int) = _ui.update { it.copy(pollIntervalSec = sec, pollCountdownSec = sec) }
    fun updateWorkerUrl(url: String) = _ui.update { it.copy(workerBaseUrl = url) }

    fun openMatch(match: LiveMatch) {
        _ui.update { it.copy(activeMatch = match, matchDetailLoading = true, matchDetail = MatchDetailBundle()) }
        viewModelScope.launch {
            try {
                val bundle = api.fetchMatchSummary(match)
                _ui.update { it.copy(matchDetail = bundle, matchDetailLoading = false) }
            } catch (e: Exception) {
                _ui.update { it.copy(matchDetail = MatchDetailBundle(error = e.localizedMessage), matchDetailLoading = false) }
            }
        }
    }

    fun closeMatch() = _ui.update { it.copy(activeMatch = null) }

    fun loadStandings(leagueSlug: String = _ui.value.standingsLeagueSlug) {
        _ui.update { it.copy(standingsLeagueSlug = leagueSlug, standingsLoading = true) }
        viewModelScope.launch {
            try {
                val (season, rows) = api.fetchStandings(leagueSlug)
                _ui.update { it.copy(standingsSeason = season, standings = rows, standingsLoading = false) }
            } catch (e: Exception) {
                _ui.update { it.copy(standings = emptyList(), standingsLoading = false) }
            }
        }
    }

    fun formattedLiveClock(match: LiveMatch, withSeconds: Boolean): String {
        if (match.state != MatchState.LIVE) return match.statusDetail
        if (match.isHalfTime) return if (_ui.value.isArabic) "استراحة" else "HT"
        val (min, sec) = _ui.value.liveClocks[match.id] ?: (match.clockMinute to 0)
        return if (withSeconds) "%02d:%02d".format(min, sec) else "${min}'"
    }
}
