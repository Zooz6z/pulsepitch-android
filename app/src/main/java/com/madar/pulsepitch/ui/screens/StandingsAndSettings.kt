package com.madar.pulsepitch.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.madar.pulsepitch.data.model.SUPPORTED_LEAGUES
import com.madar.pulsepitch.ui.components.TeamCrest
import com.madar.pulsepitch.ui.viewmodel.MatchesViewModel
import com.madar.pulsepitch.ui.viewmodel.PulsePitchUiState

@Composable
fun StandingsScreen(
    state: PulsePitchUiState,
    vm: MatchesViewModel,
    contentPadding: PaddingValues
) {
    val ar = state.isArabic
    LaunchedEffect(Unit) {
        if (state.standings.isEmpty()) vm.loadStandings()
    }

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
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(SUPPORTED_LEAGUES.filter { it.supportsStandings }) { lg ->
                    FilterChip(
                        selected = state.standingsLeagueSlug == lg.slug,
                        onClick = { vm.loadStandings(lg.slug) },
                        label = { Text(if (ar) lg.nameAr else lg.nameEn, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                    )
                }
            }
        }

        if (state.standingsLoading) {
            item {
                Box(Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
        } else {
            items(state.standings) { row ->
                Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(row.rank, fontWeight = FontWeight.Black, fontSize = 13.sp, modifier = Modifier.width(26.dp))
                        TeamCrest(row.logoUrl, row.teamShort, 24.dp)
                        Spacer(Modifier.width(8.dp))
                        Text(row.teamName, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        Text(row.played, fontSize = 12.sp, modifier = Modifier.width(26.dp))
                        Text(row.goalDiff, fontSize = 12.sp, modifier = Modifier.width(34.dp))
                        Text(row.points, fontWeight = FontWeight.Black, fontSize = 14.sp, color = MaterialTheme.colorScheme.primary, modifier = Modifier.width(30.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    state: PulsePitchUiState,
    vm: MatchesViewModel,
    contentPadding: PaddingValues
) {
    val ar = state.isArabic
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + 8.dp,
            bottom = contentPadding.calculateBottomPadding() + 110.dp,
            start = 14.dp,
            end = 14.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surface) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(if (ar) "الوضع الليلي (Stadium Obsidian)" else "Dark Mode", fontWeight = FontWeight.Bold)
                        Switch(checked = state.darkTheme, onCheckedChange = { vm.toggleTheme() })
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(if (ar) "اللغة العربية" else "Arabic Language", fontWeight = FontWeight.Bold)
                        Switch(checked = state.isArabic, onCheckedChange = { vm.toggleLanguage() })
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(if (ar) "الاهتزازات اللمسية (Haptics)" else "Haptic Feedback", fontWeight = FontWeight.Bold)
                        Switch(checked = state.hapticEnabled, onCheckedChange = { vm.toggleHaptics() })
                    }
                }
            }
        }

        item {
            Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surface) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(if (ar) "سرعة التحديث التلقائي (ثواني)" else "Auto-Refresh Interval", fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(10, 15, 30, 0).forEach { sec ->
                            FilterChip(
                                selected = state.pollIntervalSec == sec,
                                onClick = { vm.setPollInterval(sec) },
                                label = { Text(if (sec == 0) (if (ar) "إيقاف" else "Off") else "${sec}s") }
                            )
                        }
                    }
                }
            }
        }

        item {
            Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surface) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(if (ar) "رابط Cloudflare Worker (اختياري للكاش)" else "Optional Cloudflare Worker URL", fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = state.workerBaseUrl,
                        onValueChange = vm::updateWorkerUrl,
                        singleLine = true,
                        placeholder = { Text("https://pulsepitch.yourname.workers.dev", fontSize = 12.sp) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = if (ar) "اتركه فارغًا للاتصال المباشر المجاني بـ ESPN بدون أي API Key." else "Leave empty to connect directly to ESPN Public API with zero API key.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
