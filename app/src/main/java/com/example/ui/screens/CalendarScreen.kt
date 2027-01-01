package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.CalendarDayItem
import com.example.domain.CalendarMath
import com.example.domain.DayStatus
import com.example.domain.formatPeso
import com.example.domain.formatPesoCompact
import com.example.ui.PesoJarUiState
import com.example.ui.components.LocalArtImage
import com.example.ui.components.jarIconFor
import com.example.ui.components.jarSwatchFor
import com.example.ui.theme.PesoJarThemeTokens

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(
    state: PesoJarUiState.Ready,
    onSelectJar: (Long) -> Unit,
    onOpenJarsTab: () -> Unit,
    onShiftMonth: (Int) -> Unit,
    onJumpToToday: () -> Unit,
    onQuickSaveToday: () -> Unit,
    onToggleDay: (CalendarDayItem) -> Unit,
    onEditDay: (CalendarDayItem) -> Unit,
    onOpenCatchUp: () -> Unit,
    onOpenSmartMatch: () -> Unit,
    onOpenShuffleBoard: () -> Unit,
    onOpenHistory: () -> Unit,
    onShareCard: () -> Unit,
    contentPadding: PaddingValues = PaddingValues()
) {
    val haptic = LocalHapticFeedback.current
    val extended = PesoJarThemeTokens.extended
    var jarMenuExpanded by remember { mutableStateOf(false) }

    val analytics = state.analytics
    val activeJar = state.activeJar
    val jarSwatch = jarSwatchFor(activeJar.colorKey)
    val monthName = CalendarMath.monthName(state.selectedMonth)
    val isCurrentMonthShown = activeJar.year == state.today.year && state.selectedMonth == state.today.month

    val animatedProgress by animateFloatAsState(
        targetValue = analytics.completionFraction,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "hero_progress"
    )

    val monthProgressFraction = if (state.monthTargetTotal > 0) {
        (state.monthSavedTotal / state.monthTargetTotal).toFloat().coerceIn(0f, 1f)
    } else 0f

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = contentPadding.calculateTopPadding() + 12.dp,
                bottom = contentPadding.calculateBottomPadding() + 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top Header: Jar Switcher + Freeze & Streak Pills
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Box {
                        Surface(
                            onClick = { jarMenuExpanded = true },
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, extended.cardBorder),
                            modifier = Modifier.testTag("jar_switcher_chip")
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 8.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(jarSwatch.softBg),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = jarIconFor(activeJar.iconKey),
                                        contentDescription = null,
                                        tint = jarSwatch.accent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Text(
                                    text = activeJar.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.widthIn(max = 148.dp)
                                )
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = stringResource(R.string.cd_switch_jar),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = jarMenuExpanded,
                            onDismissRequest = { jarMenuExpanded = false }
                        ) {
                            state.jarSummaries.forEach { summary ->
                                val swatch = jarSwatchFor(summary.jar.colorKey)
                                DropdownMenuItem(
                                    text = {
                                        Column {
                                            Text(
                                                text = summary.jar.name,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = if (summary.jar.id == activeJar.id) FontWeight.Bold else FontWeight.Medium
                                            )
                                            Text(
                                                text = "${summary.rank.title} · ${formatPeso(summary.savedTotal)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = jarIconFor(summary.jar.iconKey),
                                            contentDescription = null,
                                            tint = swatch.accent
                                        )
                                    },
                                    trailingIcon = {
                                        if (summary.jar.id == activeJar.id) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    },
                                    onClick = {
                                        jarMenuExpanded = false
                                        onSelectJar(summary.jar.id)
                                    }
                                )
                            }
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "Manage all jars",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                },
                                onClick = {
                                    jarMenuExpanded = false
                                    onOpenJarsTab()
                                }
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Streak Freeze Token Pill
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color(0xFFE0F2FE),
                            border = BorderStroke(1.dp, Color(0xFF0284C7).copy(alpha = 0.28f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AcUnit,
                                    contentDescription = "${analytics.freezeStatus.availableTokens} streak freezes available",
                                    tint = Color(0xFF0369A1),
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "${analytics.freezeStatus.availableTokens}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color(0xFF0369A1)
                                )
                            }
                        }

                        // Streak Badge
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = extended.goldContainer,
                            border = BorderStroke(1.dp, extended.goldAccent.copy(alpha = 0.25f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LocalFireDepartment,
                                    contentDescription = null,
                                    tint = extended.goldAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "${analytics.currentStreak}d",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = extended.goldAccent
                                )
                            }
                        }
                    }
                }
            }

            // Hero Balance Card with Rank Tier Pill & Share Button
            item {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    shadowElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        LocalArtImage(
                            resId = R.drawable.img_hero_emerald,
                            contentDescription = stringResource(R.string.cd_hero_banner),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.matchParentSize()
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            Color(0xDC034433),
                                            Color(0xA6045D44),
                                            Color(0x44047857)
                                        )
                                    )
                                )
                        )

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = Color(0xFFFBBF24)
                                    ) {
                                        Text(
                                            text = analytics.rankInfo.current.title.uppercase(),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF064E3B),
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                    Text(
                                        text = analytics.challengeMode.shortLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFFD1FAE5)
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = onOpenHistory,
                                        modifier = Modifier.testTag("hero_history_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.History,
                                            contentDescription = "Open deposit history",
                                            tint = Color.White,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = onShareCard,
                                        modifier = Modifier.testTag("hero_share_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Share,
                                            contentDescription = "Share progress card",
                                            tint = Color.White,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }

                            AnimatedContent(
                                targetState = formatPeso(analytics.savedTotal),
                                label = "hero_total"
                            ) { formatted ->
                                Text(
                                    text = formatted,
                                    style = MaterialTheme.typography.displayLarge,
                                    color = Color.White,
                                    maxLines = 1,
                                    modifier = Modifier.testTag("hero_total_saved")
                                )
                            }

                            Text(
                                text = "of ${formatPeso(analytics.targetTotal)} goal  •  ${analytics.savedDaysCount} / ${analytics.totalDaysInYear} days  •  ${(analytics.completionFraction * 100).toInt()}%",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFFE6F8F1)
                            )

                            LinearProgressIndicator(
                                progress = { animatedProgress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(50)),
                                color = Color(0xFFFBBF24),
                                trackColor = Color.White.copy(alpha = 0.22f),
                                strokeCap = StrokeCap.Round
                            )
                        }
                    }
                }
            }

            // Smart Action Row: "I Have ₱X Today" Matcher + "Pick Any Day" Shuffle Board
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        onClick = onOpenSmartMatch,
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("open_smart_match_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = "I Have ₱X",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Auto-match days",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Surface(
                        onClick = onOpenShuffleBoard,
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, extended.cardBorder),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("open_shuffle_board_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(extended.goldContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Shuffle,
                                    contentDescription = null,
                                    tint = extended.goldAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = "Pick Any Day",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Shuffle ₱1–₱${analytics.totalDaysInYear}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Today's Quick Check-In Card
            if (activeJar.year == state.today.year) {
                item {
                    val todayItem = remember(state.today, analytics.todayCheckIn, activeJar) {
                        CalendarDayItem(
                            date = state.today,
                            dayOfYear = state.today.dayOfYear,
                            targetAmount = analytics.todayTargetAmount,
                            savedAmount = analytics.todayCheckIn?.savedAmount,
                            note = analytics.todayCheckIn?.note.orEmpty(),
                            savedAt = analytics.todayCheckIn?.savedAt,
                            status = if (analytics.isTodaySaved) DayStatus.SAVED else DayStatus.TODAY
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (analytics.isTodaySaved) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                            } else {
                                extended.goldAccent.copy(alpha = 0.45f)
                            }
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "Today · ${state.today.shortLabel}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = MaterialTheme.colorScheme.surfaceVariant
                                    ) {
                                        Text(
                                            text = "Day ${state.today.dayOfYear}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = if (analytics.isTodaySaved) {
                                        "Saved ${formatPeso(analytics.todayCheckIn?.savedAmount ?: analytics.todayTargetAmount)}"
                                    } else {
                                        "Daily target: ${formatPeso(analytics.todayTargetAmount)}"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (analytics.isTodaySaved) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                IconButton(
                                    onClick = { onEditDay(todayItem) },
                                    modifier = Modifier.testTag("edit_today_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = "Edit today's deposit",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }

                                if (analytics.isTodaySaved) {
                                    OutlinedButton(
                                        onClick = { onEditDay(todayItem) },
                                        shape = RoundedCornerShape(50),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                                        modifier = Modifier.testTag("today_saved_pill")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = "Saved",
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                } else {
                                    Button(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            onQuickSaveToday()
                                        },
                                        shape = RoundedCornerShape(50),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.primary
                                        ),
                                        modifier = Modifier.testTag("save_today_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text("Save ${formatPeso(analytics.todayTargetAmount)}")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Gentle Catch-Up Banner
            item {
                AnimatedVisibility(
                    visible = analytics.catchUpPlan.missedDays.isNotEmpty(),
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    val missedCount = analytics.catchUpPlan.missedDays.size
                    val missedTotal = analytics.catchUpPlan.totalMissedAmount
                    Surface(
                        onClick = onOpenCatchUp,
                        shape = RoundedCornerShape(20.dp),
                        color = extended.missedContainer,
                        border = BorderStroke(1.dp, extended.missedAccent.copy(alpha = 0.25f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("catch_up_banner")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(extended.missedAccent.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Schedule,
                                    contentDescription = stringResource(R.string.cd_catch_up),
                                    tint = extended.missedAccent,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "$missedCount missed day${if (missedCount == 1) "" else "s"} · ${formatPeso(missedTotal)}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = extended.missedAccent
                                )
                                Text(
                                    text = if (analytics.freezeStatus.availableTokens > 0) {
                                        "Catch up or use a Streak Freeze (${analytics.freezeStatus.availableTokens} left)"
                                    } else {
                                        "Or add ${formatPeso(analytics.catchUpPlan.spreadSevenDayExtra)}/day over 7 days"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "Catch up",
                                style = MaterialTheme.typography.labelLarge,
                                color = extended.missedAccent
                            )
                        }
                    }
                }
            }

            // Interactive Monthly Calendar Grid Card
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, extended.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            IconButton(
                                onClick = { onShiftMonth(-1) },
                                enabled = state.selectedMonth > 1,
                                modifier = Modifier.testTag("prev_month_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                    contentDescription = stringResource(R.string.cd_prev_month)
                                )
                            }

                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "$monthName ${activeJar.year}",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${formatPeso(state.monthSavedTotal)} of ${formatPeso(state.monthTargetTotal)} saved",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            IconButton(
                                onClick = { onShiftMonth(1) },
                                enabled = state.selectedMonth < 12,
                                modifier = Modifier.testTag("next_month_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = stringResource(R.string.cd_next_month)
                                )
                            }
                        }

                        LinearProgressIndicator(
                            progress = { monthProgressFraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(50)),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            strokeCap = StrokeCap.Round
                        )

                        if (!isCurrentMonthShown && activeJar.year == state.today.year) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                TextButton(
                                    onClick = onJumpToToday,
                                    modifier = Modifier.testTag("jump_today_button")
                                ) {
                                    Text("Jump to Today")
                                }
                            }
                        }

                        Row(modifier = Modifier.fillMaxWidth()) {
                            CalendarMath.weekdayHeaders.forEach { day ->
                                Text(
                                    text = day,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        val leadingBlanks = CalendarMath.dayOfWeek(activeJar.year, state.selectedMonth, 1)
                        val cells: List<CalendarDayItem?> = List(leadingBlanks) { null } + state.monthDays
                        val rows = cells.chunked(7)

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            rows.forEach { week ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    for (idx in 0 until 7) {
                                        val item = week.getOrNull(idx)
                                        if (item == null) {
                                            Spacer(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(54.dp)
                                            )
                                        } else {
                                            CalendarDayCell(
                                                item = item,
                                                modifier = Modifier.weight(1f),
                                                onClick = {
                                                    if (item.status == DayStatus.SAVED || item.status == DayStatus.FROZEN) {
                                                        onEditDay(item)
                                                    } else {
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        onToggleDay(item)
                                                    }
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            LegendDot(color = MaterialTheme.colorScheme.primary, label = "Saved")
                            LegendDot(color = Color(0xFF0284C7), label = "Freeze")
                            LegendDot(color = extended.goldAccent, label = "Today")
                            LegendDot(color = extended.missedAccent, label = "Missed")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarDayCell(
    item: CalendarDayItem,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val extended = PesoJarThemeTokens.extended
    val isSaved = item.status == DayStatus.SAVED
    val isFrozen = item.status == DayStatus.FROZEN
    val isToday = item.status == DayStatus.TODAY
    val isMissed = item.status == DayStatus.MISSED

    val scale by animateFloatAsState(
        targetValue = if (isSaved) 1.0f else 0.98f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "day_scale"
    )

    val containerColor = when (item.status) {
        DayStatus.SAVED -> MaterialTheme.colorScheme.primary
        DayStatus.FROZEN -> Color(0xFFE0F2FE)
        DayStatus.TODAY -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
        DayStatus.MISSED -> extended.missedContainer.copy(alpha = 0.72f)
        DayStatus.UPCOMING -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    }

    val borderColor = when (item.status) {
        DayStatus.SAVED -> MaterialTheme.colorScheme.primary
        DayStatus.FROZEN -> Color(0xFF0284C7).copy(alpha = 0.45f)
        DayStatus.TODAY -> extended.goldAccent
        DayStatus.MISSED -> extended.missedAccent.copy(alpha = 0.35f)
        DayStatus.UPCOMING -> Color.Transparent
    }

    val numberColor = when (item.status) {
        DayStatus.SAVED -> MaterialTheme.colorScheme.onPrimary
        DayStatus.FROZEN -> Color(0xFF0369A1)
        DayStatus.TODAY -> MaterialTheme.colorScheme.onPrimaryContainer
        DayStatus.MISSED -> extended.missedAccent
        DayStatus.UPCOMING -> MaterialTheme.colorScheme.onSurface
    }

    val amountColor = when (item.status) {
        DayStatus.SAVED -> MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f)
        DayStatus.FROZEN -> Color(0xFF0369A1).copy(alpha = 0.85f)
        DayStatus.TODAY -> MaterialTheme.colorScheme.primary
        DayStatus.MISSED -> extended.missedAccent.copy(alpha = 0.85f)
        DayStatus.UPCOMING -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    val isBeyondGoal = !isSaved && !isFrozen && item.targetAmount <= 0.0

    val statusText = when {
        item.status == DayStatus.SAVED -> "saved ${formatPeso(item.savedAmount ?: item.targetAmount)}"
        item.status == DayStatus.FROZEN -> "streak frozen"
        isBeyondGoal -> "outside goal duration"
        item.status == DayStatus.TODAY -> "today, target ${formatPeso(item.targetAmount)}"
        item.status == DayStatus.MISSED -> "missed, target ${formatPeso(item.targetAmount)}"
        else -> "target ${formatPeso(item.targetAmount)}"
    }

    val displayPeso = if (isSaved) {
        val amount = item.savedAmount ?: item.targetAmount
        if (amount >= 1000) formatPesoCompact(amount) else formatPeso(amount, showDecimalsIfNeeded = false)
    } else if (isFrozen) {
        "Freeze"
    } else if (isBeyondGoal) {
        "—"
    } else {
        if (item.targetAmount >= 1000) formatPesoCompact(item.targetAmount) else formatPeso(item.targetAmount, showDecimalsIfNeeded = false)
    }

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .scale(scale)
            .height(54.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(containerColor)
            .border(
                width = if (isToday) 2.dp else 1.dp,
                color = borderColor,
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
            .testTag("calendar_day_${item.dayOfYear}")
            .semantics {
                contentDescription = "${item.date.fullLabel}, Day ${item.dayOfYear}, $statusText"
            },
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "${item.date.day}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (isToday || isSaved || isFrozen) FontWeight.Bold else FontWeight.SemiBold,
                    color = numberColor
                )
                if (isSaved) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(11.dp)
                    )
                } else if (isFrozen) {
                    Icon(
                        imageVector = Icons.Rounded.AcUnit,
                        contentDescription = null,
                        tint = Color(0xFF0369A1),
                        modifier = Modifier.size(11.dp)
                    )
                }
            }
            Text(
                text = displayPeso,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                color = amountColor,
                maxLines = 1
            )
        }

        if (isMissed) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(extended.missedAccent)
            )
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
