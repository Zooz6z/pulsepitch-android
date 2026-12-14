package com.madar.pulsepitch

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.madar.pulsepitch.ui.components.FloatingLiquidGlassDock
import com.madar.pulsepitch.ui.components.LiquidGlassSurface
import com.madar.pulsepitch.ui.screens.MatchCenterSheet
import com.madar.pulsepitch.ui.screens.MatchesScreen
import com.madar.pulsepitch.ui.screens.SettingsScreen
import com.madar.pulsepitch.ui.screens.StandingsScreen
import com.madar.pulsepitch.ui.theme.PitchEmerald
import com.madar.pulsepitch.ui.theme.PulsePitchTheme
import com.madar.pulsepitch.ui.viewmodel.MatchesViewModel
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: MatchesViewModel = viewModel()
            val state by vm.ui.collectAsState()
            val hazeState = rememberHazeState()
            var navIndex by remember { mutableIntStateOf(0) }

            val direction = if (state.isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr
            CompositionLocalProvider(LocalLayoutDirection provides direction) {
                PulsePitchTheme(darkTheme = state.darkTheme, hazeState = hazeState) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background)
                    ) {
                        // Main Scrollable Layer marked as Haze Source for real refraction
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .hazeSource(state = hazeState)
                        ) {
                            val topPad = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 74.dp
                            val botPad = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                            val pad = PaddingValues(top = topPad, bottom = botPad)

                            when (navIndex) {
                                0 -> MatchesScreen(state = state, vm = vm, contentPadding = pad)
                                1 -> StandingsScreen(state = state, vm = vm, contentPadding = pad)
                                else -> SettingsScreen(state = state, vm = vm, contentPadding = pad)
                            }
                        }

                        // Floating Optical Liquid Glass Top Bar
                        LiquidGlassSurface(
                            darkTheme = state.darkTheme,
                            cornerRadius = 24.dp,
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .statusBarsPadding()
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                                .fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = if (state.isArabic) "نبض الملعب" else "PulsePitch",
                                        fontWeight = FontWeight.Black,
                                        fontSize = 17.sp
                                    )
                                    val sub = buildString {
                                        append(if (state.isArabic) "مباشر ESPN" else "ESPN Live")
                                        state.latencyMs?.let { append(" • ${it}ms") }
                                        if (state.pollIntervalSec > 0) append(" • ${state.pollCountdownSec}s")
                                    }
                                    Text(sub, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                IconButton(onClick = { vm.refreshMatches(false) }) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = "Refresh")
                                }
                            }
                        }

                        // Live Goal Floating Glass Toast
                        AnimatedVisibility(
                            visible = state.goalBanner != null,
                            enter = slideInVertically { -it } + fadeIn(),
                            exit = slideOutVertically { -it } + fadeOut(),
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .statusBarsPadding()
                                .padding(top = 74.dp, start = 16.dp, end = 16.dp)
                        ) {
                            state.goalBanner?.let { g ->
                                LiquidGlassSurface(darkTheme = state.darkTheme, cornerRadius = 20.dp) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(Brush.horizontalGradient(listOf(PitchEmerald.copy(alpha = 0.25f), Color.Transparent)))
                                            .padding(14.dp)
                                    ) {
                                        Text(g.title, fontWeight = FontWeight.Black, fontSize = 14.sp, color = PitchEmerald)
                                        Text(g.scoreLine, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    }
                                }
                            }
                        }

                        // Floating Draggable Liquid Glass Bottom Dock
                        FloatingLiquidGlassDock(
                            selectedIndex = navIndex,
                            onSelect = { navIndex = it },
                            darkTheme = state.darkTheme,
                            isArabic = state.isArabic,
                            hapticEnabled = state.hapticEnabled,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .navigationBarsPadding()
                        )

                        // Match Center Bottom Sheet
                        state.activeMatch?.let { selected ->
                            MatchCenterSheet(
                                match = selected,
                                state = state,
                                vm = vm,
                                onDismiss = vm::closeMatch
                            )
                        }
                    }
                }
            }
        }
    }
}
