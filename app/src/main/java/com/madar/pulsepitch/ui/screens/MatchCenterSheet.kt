package com.madar.pulsepitch.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.madar.pulsepitch.data.model.EventKind
import com.madar.pulsepitch.data.model.LiveMatch
import com.madar.pulsepitch.data.model.MatchState
import com.madar.pulsepitch.ui.components.FootballPitchLineupView
import com.madar.pulsepitch.ui.components.LiveCircularClockRing
import com.madar.pulsepitch.ui.components.TeamCrest
import com.madar.pulsepitch.ui.theme.PitchEmerald
import com.madar.pulsepitch.ui.theme.StatSky
import com.madar.pulsepitch.ui.viewmodel.MatchesViewModel
import com.madar.pulsepitch.ui.viewmodel.PulsePitchUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MatchCenterSheet(
    match: LiveMatch,
    state: PulsePitchUiState,
    vm: MatchesViewModel,
    onDismiss: () -> Unit
) {
    val ar = state.isArabic
    var selectedTab by remember { mutableIntStateOf(0) }
    var lineupSide by remember { mutableIntStateOf(0) }
    val tabs = if (ar) listOf("الأحداث", "التفاصيل", "التشكيل", "الإحصائيات") else listOf("Events", "Details", "Lineups", "Stats")

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.88f)
                .padding(horizontal = 16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(match.leagueName, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close")
                }
            }

            // Scoreboard + Second-by-Second Circular Ring
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                    TeamCrest(match.home.logoUrl, match.home.shortName, 48.dp)
                    Spacer(Modifier.height(6.dp))
                    Text(match.home.name, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (match.state != MatchState.UPCOMING) {
                        Text("${match.home.score}", fontSize = 30.sp, fontWeight = FontWeight.Black)
                    }
                    if (match.state == MatchState.LIVE) {
                        LiveCircularClockRing(
                            minute = state.liveClocks[match.id]?.first ?: match.clockMinute,
                            clockText = vm.formattedLiveClock(match, withSeconds = true),
                            size = 64.dp
                        )
                    } else {
                        Text(match.statusDetail.ifBlank { "VS" }, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                    if (match.state != MatchState.UPCOMING) {
                        Text("${match.away.score}", fontSize = 30.sp, fontWeight = FontWeight.Black)
                    }
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                    TeamCrest(match.away.logoUrl, match.away.shortName, 48.dp)
                    Spacer(Modifier.height(6.dp))
                    Text(match.away.name, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
                }
            }

            Spacer(Modifier.height(8.dp))

            TabRow(selectedTabIndex = selectedTab, containerColor = Color.Transparent) {
                tabs.forEachIndexed { idx, label ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = { Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            if (state.matchDetailLoading) {
                Box(Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 28.dp)
                ) {
                    when (selectedTab) {
                        0 -> {
                            val evs = state.matchDetail.events
                            if (evs.isEmpty()) {
                                item { Text(if (ar) "لا توجد أحداث مسجلة حتى الآن." else "No events yet.", modifier = Modifier.fillMaxWidth().padding(24.dp), textAlign = TextAlign.Center) }
                            } else {
                                items(evs) { ev ->
                                    val icon = when (ev.kind) {
                                        EventKind.GOAL -> "⚽"
                                        EventKind.YELLOW -> "🟨"
                                        EventKind.RED -> "🟥"
                                        EventKind.SUB -> "⇄"
                                        EventKind.INFO -> "•"
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.04f)).padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier.size(36.dp).clip(CircleShape).background(PitchEmerald.copy(alpha = 0.14f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(ev.minute.ifBlank { "-" }, fontSize = 11.sp, fontWeight = FontWeight.Black, color = PitchEmerald)
                                        }
                                        Text(icon, fontSize = 16.sp)
                                        Column(Modifier.weight(1f)) {
                                            if (ev.playerName.isNotBlank()) Text(ev.playerName, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                                            Text(ev.detail, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                        }
                        1 -> {
                            val rows = listOf(
                                (if (ar) "البطولة" else "Competition") to match.leagueName,
                                (if (ar) "الملعب" else "Stadium") to match.venue.ifBlank { "—" },
                                (if (ar) "المدينة" else "City") to match.city.ifBlank { "—" },
                                (if (ar) "القناة الناقلة" else "Broadcast") to match.broadcast.ifBlank { "ESPN / Live" },
                                (if (ar) "الحضور الجماهيري" else "Attendance") to if (match.attendance > 0) match.attendance.toString() else "—"
                            )
                            items(rows) { (k, v) ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.04f)).padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(k, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(v, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }
                        2 -> {
                            val lineups = state.matchDetail.lineups
                            if (lineups.isEmpty()) {
                                item { Text(if (ar) "التشكيل الرسمي لم يُعلن بعد." else "Lineups not available yet.", modifier = Modifier.fillMaxWidth().padding(24.dp), textAlign = TextAlign.Center) }
                            } else {
                                item {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        lineups.forEachIndexed { idx, team ->
                                            FilterChip(
                                                selected = lineupSide == idx,
                                                onClick = { lineupSide = idx },
                                                label = { Text(team.teamName, fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }
                                val currentTeam = lineups.getOrNull(lineupSide) ?: lineups.first()
                                item {
                                    FootballPitchLineupView(
                                        starters = currentTeam.starters,
                                        teamColor = if (lineupSide == 0) PitchEmerald else StatSky
                                    )
                                }
                            }
                        }
                        3 -> {
                            val stats = state.matchDetail.stats
                            if (stats.isEmpty()) {
                                item { Text(if (ar) "الإحصائيات غير متاحة حاليًا." else "Stats unavailable.", modifier = Modifier.fillMaxWidth().padding(24.dp), textAlign = TextAlign.Center) }
                            } else {
                                items(stats) { st ->
                                    val tot = (st.homeValue + st.awayValue).coerceAtLeast(1f)
                                    val hFrac = (st.homeValue / tot).coerceIn(0.05f, 0.95f)
                                    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text(st.homeDisplay, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                                            Text(if (ar) st.labelAr else st.labelEn, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text(st.awayDisplay, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                                        }
                                        Spacer(Modifier.height(6.dp))
                                        Row(Modifier.fillMaxWidth().height(8.dp).clip(CircleShape)) {
                                            Box(Modifier.weight(hFrac).fillMaxHeight().background(StatSky))
                                            Spacer(Modifier.width(3.dp))
                                            Box(Modifier.weight(1f - hFrac).fillMaxHeight().background(PitchEmerald))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
