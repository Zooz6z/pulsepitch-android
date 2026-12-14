package com.madar.pulsepitch.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.madar.pulsepitch.data.model.LiveMatch
import com.madar.pulsepitch.data.model.MatchState
import com.madar.pulsepitch.data.model.SUPPORTED_LEAGUES
import com.madar.pulsepitch.ui.components.LiveCircularClockRing
import com.madar.pulsepitch.ui.components.TeamCrest
import com.madar.pulsepitch.ui.theme.LiveCrimson
import com.madar.pulsepitch.ui.viewmodel.MatchesViewModel
import com.madar.pulsepitch.ui.viewmodel.PulsePitchUiState

@Composable
fun MatchesScreen(
    state: PulsePitchUiState,
    vm: MatchesViewModel,
    contentPadding: PaddingValues
) {
    val haptics = LocalHapticFeedback.current
    val ar = state.isArabic

    val filtered = state.matches.filter { m ->
        val passLive = !state.liveOnly || m.state == MatchState.LIVE
        val q = state.searchQuery.trim()
        val passSearch = q.isEmpty() ||
            m.home.name.contains(q, ignoreCase = true) ||
            m.away.name.contains(q, ignoreCase = true) ||
            m.leagueName.contains(q, ignoreCase = true)
        passLive && passSearch
    }
    val grouped = filtered.groupBy { it.leagueName }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + 8.dp,
            bottom = contentPadding.calculateBottomPadding() + 110.dp,
            start = 14.dp,
            end = 14.dp
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Date Selector + Live Only Pill
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        -1 to (if (ar) "أمس" else "Yesterday"),
                        0 to (if (ar) "اليوم" else "Today"),
                        1 to (if (ar) "غدًا" else "Tomorrow")
                    ).forEach { (off, label) ->
                        val active = state.selectedDateOffset == off
                        FilterChip(
                            selected = active,
                            onClick = {
                                if (state.hapticEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                vm.selectDateOffset(off)
                            },
                            label = { Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                        )
                    }
                }
                FilterChip(
                    selected = state.liveOnly,
                    onClick = {
                        if (state.hapticEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        vm.toggleLiveOnly()
                    },
                    label = {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Box(Modifier.size(7.dp).clip(CircleShape).background(LiveCrimson))
                            Text(if (ar) "مباشر" else "LIVE", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                )
            }
        }

        // Search Bar
        item {
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = vm::updateSearch,
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                placeholder = { Text(if (ar) "ابحث عن فريق أو بطولة..." else "Search team or league...", fontSize = 13.sp) },
                modifier = Modifier.fillMaxWidth()
            )
        }

        // League Pills (Egyptian + Arab + European)
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(SUPPORTED_LEAGUES) { league ->
                    val active = state.selectedLeagueSlug == league.slug
                    FilterChip(
                        selected = active,
                        onClick = {
                            if (state.hapticEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            vm.selectLeague(league.slug)
                        },
                        label = {
                            Text(
                                text = if (ar) league.nameAr else league.nameEn,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    )
                }
            }
        }

        if (state.isLoading && state.matches.isEmpty()) {
            item {
                Box(Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
        } else if (state.errorMessage != null && state.matches.isEmpty()) {
            item {
                Card(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(state.errorMessage, color = LiveCrimson, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(10.dp))
                        Button(onClick = { vm.refreshMatches(false) }) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(if (ar) "إعادة المحاولة" else "Retry")
                        }
                    }
                }
            }
        } else if (grouped.isEmpty()) {
            item {
                Card(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = if (ar) "لا توجد مباريات في هذا اليوم لهذه البطولة." else "No fixtures scheduled for this day/league.",
                        modifier = Modifier.padding(28.dp).fillMaxWidth(),
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            grouped.forEach { (leagueTitle, leagueMatches) ->
                item(key = "hdr_$leagueTitle") {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp, start = 4.dp, end = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(Modifier.size(8.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary))
                            Text(leagueTitle, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                        }
                        Text("${leagueMatches.size}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                items(leagueMatches, key = { it.id }) { match ->
                    MatchRowCard(
                        match = match,
                        clockMinText = vm.formattedLiveClock(match, withSeconds = false),
                        liveMin = state.liveClocks[match.id]?.first ?: match.clockMinute,
                        isArabic = ar,
                        onClick = {
                            if (state.hapticEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            vm.openMatch(match)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun MatchRowCard(
    match: LiveMatch,
    clockMinText: String,
    liveMin: Int,
    isArabic: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Home Team
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = match.home.name,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Spacer(Modifier.width(8.dp))
                TeamCrest(match.home.logoUrl, match.home.shortName, 30.dp)
            }

            // Center Score + Circular Progress Ring
            Row(
                modifier = Modifier.widthIn(min = 108.dp).padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                when (match.state) {
                    MatchState.LIVE -> {
                        Text("${match.home.score}", fontSize = 18.sp, fontWeight = FontWeight.Black)
                        Spacer(Modifier.width(8.dp))
                        LiveCircularClockRing(minute = liveMin, clockText = clockMinText, size = 44.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("${match.away.score}", fontSize = 18.sp, fontWeight = FontWeight.Black)
                    }
                    MatchState.FINISHED -> {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${match.home.score} - ${match.away.score}", fontSize = 16.sp, fontWeight = FontWeight.Black)
                            Text(if (isArabic) "انتهت" else "FT", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    MatchState.UPCOMING -> {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f))
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = match.statusDetail.ifBlank { "VS" },
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Away Team
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.Start,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TeamCrest(match.away.logoUrl, match.away.shortName, 30.dp)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = match.away.name,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
            }
        }
    }
}
