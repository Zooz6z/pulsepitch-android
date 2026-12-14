package com.madar.pulsepitch.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.madar.pulsepitch.data.model.LineupPlayer
import com.madar.pulsepitch.ui.theme.LocalHazeState
import com.madar.pulsepitch.ui.theme.PitchEmerald
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.glass.GlassStyle
import dev.chrisbanes.haze.glass.hazeGlass
import kotlin.math.roundToInt

/**
 * Optical Liquid Glass container powered by Haze 2.2.0 refraction-driven GlassStyle
 * with specular rim highlight and calibrated contrast surface.
 */
@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    darkTheme: Boolean,
    content: @Composable BoxScope.() -> Unit
) {
    val hazeState = LocalHazeState.current
    val shape = RoundedCornerShape(cornerRadius)
    val tintColor = if (darkTheme) Color(0xFF101A16).copy(alpha = 0.56f) else Color.White.copy(alpha = 0.64f)
    val rimBrush = Brush.verticalGradient(
        colors = if (darkTheme) {
            listOf(Color.White.copy(alpha = 0.28f), Color.White.copy(alpha = 0.06f))
        } else {
            listOf(Color.White.copy(alpha = 0.92f), Color(0xFF0B1B15).copy(alpha = 0.08f))
        }
    )

    Box(
        modifier = modifier
            .clip(shape)
            .hazeGlass(
                input = HazeInput.Sources(hazeState),
                style = GlassStyle.regular.then {
                    tint(tintColor)
                    shape(shape)
                }
            )
            .border(1.dp, rimBrush, shape),
        content = content
    )
}

/**
 * Floating Draggable Liquid Glass Bottom Dock ("السحبة العائمة")
 * Supports both tap and smooth finger-dragging with spring jelly lens + real Android Haptics.
 */
@Composable
fun FloatingLiquidGlassDock(
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    darkTheme: Boolean,
    isArabic: Boolean,
    hapticEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    var dockWidthPx by remember { mutableIntStateOf(0) }
    var dragOffsetPx by remember { mutableFloatStateOf(-1f) }

    val items: List<Pair<String, ImageVector>> = listOf(
        (if (isArabic) "المباريات" else "Matches") to Icons.Rounded.EmojiEvents,
        (if (isArabic) "الترتيب" else "Standings") to Icons.Rounded.BarChart,
        (if (isArabic) "الإعدادات" else "Settings") to Icons.Rounded.Settings
    )

    val itemWidthDp = with(density) { (dockWidthPx / items.size.coerceAtLeast(1)).toDp() }
    val targetOffsetDp by animateDpAsState(
        targetValue = if (dragOffsetPx >= 0f && dockWidthPx > 0) {
            with(density) { dragOffsetPx.coerceIn(0f, (dockWidthPx - dockWidthPx / items.size).toFloat()).toDp() }
        } else {
            itemWidthDp * selectedIndex
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "dock_jelly_lens"
    )

    LiquidGlassSurface(
        darkTheme = darkTheme,
        cornerRadius = 28.dp,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 14.dp)
            .height(66.dp)
            .onSizeChanged { dockWidthPx = it.width }
            .pointerInput(items.size) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        dragOffsetPx = offset.x - (dockWidthPx / (items.size * 2f))
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        val slot = (dockWidthPx / items.size.coerceAtLeast(1)).toFloat()
                        dragOffsetPx = (change.position.x - slot / 2f).coerceIn(0f, dockWidthPx - slot)
                        val hovered = (change.position.x / slot).toInt().coerceIn(0, items.lastIndex)
                        if (hovered != selectedIndex) {
                            if (hapticEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelect(hovered)
                        }
                    },
                    onDragEnd = {
                        if (dragOffsetPx >= 0f && dockWidthPx > 0) {
                            val slot = dockWidthPx / items.size.toFloat()
                            val snapped = (dragOffsetPx / slot).roundToInt().coerceIn(0, items.lastIndex)
                            onSelect(snapped)
                        }
                        dragOffsetPx = -1f
                    },
                    onDragCancel = { dragOffsetPx = -1f }
                )
            }
    ) {
        // Sliding Optical Jelly Lens Indicator
        if (dockWidthPx > 0) {
            Box(
                modifier = Modifier
                    .offset(x = targetOffsetDp)
                    .padding(6.dp)
                    .width((itemWidthDp - 12.dp).coerceAtLeast(40.dp))
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(22.dp))
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = if (darkTheme) 0.22f else 0.16f))
                    .border(
                        1.dp,
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.42f),
                        RoundedCornerShape(22.dp)
                    )
            )
        }

        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEachIndexed { idx, (label, icon) ->
                val active = idx == selectedIndex
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable {
                            if (hapticEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelect(idx)
                        },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(21.dp)
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = label,
                        fontSize = 11.sp,
                        fontWeight = if (active) FontWeight.ExtraBold else FontWeight.SemiBold,
                        color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

/**
 * Circular SVG-style Live Progress Ring Clock (62', 60:44 -> 60:45)
 */
@Composable
fun LiveCircularClockRing(
    minute: Int,
    clockText: String,
    size: Dp = 50.dp
) {
    val trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
    val progressColor = MaterialTheme.colorScheme.primary
    val sweep = ((minute.coerceIn(1, 90)) / 90f) * 360f

    Box(
        modifier = Modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
            val pad = 3.dp.toPx()
            val arcSize = Size(this.size.width - pad * 2, this.size.height - pad * 2)
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(pad, pad),
                size = arcSize,
                style = stroke
            )
            drawArc(
                color = progressColor,
                startAngle = -90f,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = Offset(pad, pad),
                size = arcSize,
                style = stroke
            )
        }
        Text(
            text = clockText,
            fontSize = if (clockText.length > 4) 11.sp else 12.sp,
            fontWeight = FontWeight.ExtraBold,
            color = progressColor
        )
    }
}

@Composable
fun TeamCrest(
    logoUrl: String,
    shortName: String,
    size: Dp = 32.dp
) {
    if (logoUrl.isNotBlank()) {
        AsyncImage(
            model = logoUrl,
            contentDescription = shortName,
            modifier = Modifier.size(size)
        )
    } else {
        Box(
            modifier = Modifier
                .size(size)
                .clip(RoundedCornerShape(10.dp))
                .background(PitchEmerald.copy(alpha = 0.2f)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = shortName.take(3),
                fontSize = 10.sp,
                fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

/**
 * Striped Green Football Pitch Lineup Visualizer
 */
@Composable
fun FootballPitchLineupView(
    starters: List<LineupPlayer>,
    teamColor: Color = PitchEmerald
) {
    val rows = remember(starters) {
        if (starters.size <= 1) listOf(starters)
        else {
            val gk = starters.take(1)
            val field = starters.drop(1)
            val chunks = field.chunked(3).take(3)
            listOf(gk) + chunks
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(340.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(Color(0xFF166A37))
            .border(1.5.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(22.dp))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stripeH = size.height / 8f
            for (i in 0 until 8) {
                if (i % 2 == 0) {
                    drawRect(
                        color = Color(0xFF1C7C42),
                        topLeft = Offset(0f, i * stripeH),
                        size = Size(size.width, stripeH)
                    )
                }
            }
            val lineColor = Color.White.copy(alpha = 0.26f)
            val stroke = Stroke(width = 1.5.dp.toPx())
            drawLine(lineColor, Offset(0f, size.height / 2f), Offset(size.width, size.height / 2f), strokeWidth = 1.5.dp.toPx())
            drawCircle(lineColor, radius = 36.dp.toPx(), center = Offset(size.width / 2f, size.height / 2f), style = stroke)
            drawRect(lineColor, topLeft = Offset(size.width * 0.22f, 0f), size = Size(size.width * 0.56f, 44.dp.toPx()), style = stroke)
            drawRect(lineColor, topLeft = Offset(size.width * 0.22f, size.height - 44.dp.toPx()), size = Size(size.width * 0.56f, 44.dp.toPx()), style = stroke)
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 14.dp, horizontal = 8.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            rows.reversed().forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    row.forEach { player ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.width(68.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(teamColor)
                                    .border(2.dp, Color.White, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = player.jersey,
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = player.name.substringAfterLast(" "),
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }
}
