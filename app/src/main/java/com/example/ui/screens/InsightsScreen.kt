package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.GrowthPoint
import com.example.domain.MilestoneBadge
import com.example.domain.MonthlyProgress
import com.example.domain.SaverRank
import com.example.domain.formatPeso
import com.example.domain.formatPesoCompact
import com.example.ui.PesoJarUiState
import com.example.ui.components.LocalArtImage
import com.example.ui.theme.PesoJarThemeTokens

@Composable
fun InsightsScreen(
    state: PesoJarUiState.Ready,
    onShareCard: () -> Unit,
    onOpenHistory: () -> Unit,
    contentPadding: PaddingValues = PaddingValues()
) {
    val extended = PesoJarThemeTokens.extended
    val analytics = state.analytics
    val rankInfo = analytics.rankInfo
    val freeze = analytics.freezeStatus
    var selectedMonthIdx by remember(state.activeJar.id) {
        mutableIntStateOf((state.today.month - 1).coerceIn(0, 11))
    }
    val selectedMonthStats = analytics.monthlyProgress.getOrNull(selectedMonthIdx)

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
                top = contentPadding.calculateTopPadding() + 14.dp,
                bottom = contentPadding.calculateBottomPadding() + 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Insights",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "${state.activeJar.name} · ${analytics.savedDaysCount} of ${analytics.totalDaysInYear} days",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        IconButton(
                            onClick = onOpenHistory,
                            modifier = Modifier.testTag("insights_history_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.History,
                                contentDescription = "Open deposit history",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        Button(
                            onClick = onShareCard,
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            modifier = Modifier.testTag("insights_share_button")
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Share")
                        }
                    }
                }
            }

            // Saver Rank Tier Badge Card (Newbie -> Starter -> Steady -> Pro -> Elite -> Grand Master -> Legend)
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = extended.goldContainer.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, extended.goldAccent.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(CircleShape)
                                    .background(extended.goldAccent.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MilitaryTech,
                                    contentDescription = null,
                                    tint = extended.goldAccent,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "CURRENT RANK",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = extended.goldAccent,
                                    letterSpacing = 0.8.sp
                                )
                                Text(
                                    text = rankInfo.current.title,
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = rankInfo.current.tagline,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        LinearProgressIndicator(
                            progress = { rankInfo.progressToNext },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(50)),
                            color = extended.goldAccent,
                            trackColor = MaterialTheme.colorScheme.surface,
                            strokeCap = StrokeCap.Round
                        )

                        Text(
                            text = if (rankInfo.next != null) {
                                "${rankInfo.daysToNext} more saved day${if (rankInfo.daysToNext == 1) "" else "s"} to reach ${rankInfo.next.title}"
                            } else {
                                "Maximum rank unlocked — Legend of PesoJar!"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        // Mini rank ladder
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(SaverRank.entries) { tier ->
                                val reached = analytics.savedDaysCount >= tier.minDays &&
                                    (tier != SaverRank.LEGEND || analytics.savedDaysCount >= analytics.totalDaysInYear)
                                val isCurrent = tier == rankInfo.current
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = when {
                                        isCurrent -> extended.goldAccent
                                        reached -> MaterialTheme.colorScheme.primaryContainer
                                        else -> MaterialTheme.colorScheme.surface.copy(alpha = 0.8f)
                                    }
                                ) {
                                    Text(
                                        text = tier.title,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = when {
                                            isCurrent -> Color.White
                                            reached -> MaterialTheme.colorScheme.primary
                                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Streak Freeze Token Wallet Card
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color(0xFFE0F2FE).copy(alpha = if (extended.isDark) 0.14f else 0.9f),
                    border = BorderStroke(1.dp, Color(0xFF0284C7).copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF0284C7).copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AcUnit,
                                contentDescription = null,
                                tint = Color(0xFF0284C7),
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${freeze.availableTokens} Streak Freeze Token${if (freeze.availableTokens == 1) "" else "s"} Ready",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Earn 1 free freeze every 14 saved days · Next in ${freeze.daysUntilNextToken} day${if (freeze.daysUntilNextToken == 1) "" else "s"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // 2x2 Key Metrics Grid
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        InsightStatTile(
                            title = "Current Streak",
                            value = "${analytics.currentStreak} days",
                            icon = Icons.Rounded.LocalFireDepartment,
                            tint = extended.goldAccent,
                            container = extended.goldContainer.copy(alpha = 0.5f),
                            modifier = Modifier.weight(1f)
                        )
                        InsightStatTile(
                            title = "Longest Streak",
                            value = "${analytics.longestStreak} days",
                            icon = Icons.Rounded.EmojiEvents,
                            tint = MaterialTheme.colorScheme.primary,
                            container = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        InsightStatTile(
                            title = "Avg Deposit",
                            value = formatPeso(analytics.averageSavedPerEntry),
                            icon = Icons.Rounded.Savings,
                            tint = MaterialTheme.colorScheme.primary,
                            container = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.weight(1f)
                        )
                        InsightStatTile(
                            title = "Remaining",
                            value = formatPesoCompact(analytics.remainingTotal),
                            icon = Icons.Rounded.Timeline,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            container = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Cumulative Growth Curve Card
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
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Cumulative Growth",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Your savings pace vs. the ideal ${formatPesoCompact(analytics.targetTotal)} ramp",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.AutoGraph,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }

                        CumulativeGrowthChart(
                            points = analytics.growthPoints,
                            maxValue = analytics.targetTotal.coerceAtLeast(1.0),
                            actualColor = MaterialTheme.colorScheme.primary,
                            idealColor = MaterialTheme.colorScheme.outline,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp)
                        )

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ChartLegendItem(color = MaterialTheme.colorScheme.primary, label = "Your saved total")
                            ChartLegendItem(color = MaterialTheme.colorScheme.outline, label = "Ideal ramp", dashed = true)
                        }
                    }
                }
            }

            // Monthly Bar Chart Card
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
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column {
                            Text(
                                text = "Monthly Breakdown",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Tap any month to inspect its target and deposits",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        MonthlyBarChart(
                            months = analytics.monthlyProgress,
                            selectedIndex = selectedMonthIdx,
                            onSelectMonth = { selectedMonthIdx = it },
                            barColor = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            selectedHighlight = extended.goldAccent,
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (selectedMonthStats != null) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = "${selectedMonthStats.fullName} ${state.activeJar.year}",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "${selectedMonthStats.savedDays} / ${selectedMonthStats.totalDays} days saved",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = formatPeso(selectedMonthStats.savedTotal),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = "of ${formatPeso(selectedMonthStats.targetTotal)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (analytics.savedDaysCount == 0) {
                item {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, extended.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            LocalArtImage(
                                resId = R.drawable.img_jar_milestone,
                                contentDescription = stringResource(R.string.cd_milestone_jar),
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .size(76.dp)
                                    .clip(RoundedCornerShape(16.dp))
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Your journey starts as a Newbie",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Log your first deposit in Calendar to climb from Newbie all the way to Elite and Legend.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    text = "Milestones",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            items(analytics.milestones, key = { it.id }) { badge ->
                MilestoneRow(badge = badge)
            }
        }
    }
}

@Composable
private fun InsightStatTile(
    title: String,
    value: String,
    icon: ImageVector,
    tint: Color,
    container: Color,
    modifier: Modifier = Modifier
) {
    val extended = PesoJarThemeTokens.extended
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = container,
        border = BorderStroke(1.dp, extended.cardBorder),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(19.dp)
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            Text(
                text = title,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun CumulativeGrowthChart(
    points: List<GrowthPoint>,
    maxValue: Double,
    actualColor: Color,
    idealColor: Color,
    modifier: Modifier = Modifier
) {
    val reveal = remember { Animatable(0f) }
    LaunchedEffect(points) {
        reveal.snapTo(0f)
        reveal.animateTo(1f, animationSpec = tween(durationMillis = 550))
    }

    val maxDays = points.lastOrNull()?.dayOfYear?.coerceAtLeast(1) ?: 365
    val description = "Cumulative growth chart comparing saved balance against ${formatPeso(maxValue)} target"

    Column(modifier = modifier.semantics { contentDescription = description }) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            val topPad = 12.dp.toPx()
            val bottomPad = 8.dp.toPx()
            val chartHeight = (size.height - topPad - bottomPad).coerceAtLeast(1f)
            val chartWidth = size.width.coerceAtLeast(1f)

            for (step in 0..3) {
                val y = topPad + chartHeight * (step / 3f)
                drawLine(
                    color = idealColor.copy(alpha = 0.25f),
                    start = Offset(0f, y),
                    end = Offset(chartWidth, y),
                    strokeWidth = 1.dp.toPx()
                )
            }

            if (points.size < 2) return@Canvas

            val idealPath = Path()
            val actualPath = Path()
            val actualFillPath = Path()

            points.forEachIndexed { index, pt ->
                val x = (pt.dayOfYear.toFloat() / maxDays) * chartWidth
                val idealY = topPad + chartHeight * (1f - (pt.idealCumulative / maxValue).toFloat().coerceIn(0f, 1f))
                val actualY = topPad + chartHeight * (1f - (pt.actualCumulative / maxValue).toFloat().coerceIn(0f, 1f) * reveal.value)

                if (index == 0) {
                    idealPath.moveTo(x, idealY)
                    actualPath.moveTo(x, actualY)
                    actualFillPath.moveTo(x, topPad + chartHeight)
                    actualFillPath.lineTo(x, actualY)
                } else {
                    idealPath.lineTo(x, idealY)
                    actualPath.lineTo(x, actualY)
                    actualFillPath.lineTo(x, actualY)
                }
            }

            actualFillPath.lineTo(chartWidth, topPad + chartHeight)
            actualFillPath.close()

            drawPath(
                path = idealPath,
                color = idealColor,
                style = Stroke(
                    width = 2.dp.toPx(),
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f))
                )
            )

            drawPath(
                path = actualFillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        actualColor.copy(alpha = 0.28f),
                        actualColor.copy(alpha = 0.02f)
                    ),
                    startY = topPad,
                    endY = topPad + chartHeight
                )
            )

            drawPath(
                path = actualPath,
                color = actualColor,
                style = Stroke(
                    width = 3.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Jan", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("Apr", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("Jul", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("Oct", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("Dec", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun MonthlyBarChart(
    months: List<MonthlyProgress>,
    selectedIndex: Int,
    onSelectMonth: (Int) -> Unit,
    barColor: Color,
    trackColor: Color,
    selectedHighlight: Color,
    modifier: Modifier = Modifier
) {
    val maxTarget = months.maxOfOrNull { it.targetTotal }?.coerceAtLeast(1.0) ?: 1.0

    Row(
        modifier = modifier.height(148.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        months.forEachIndexed { index, month ->
            val isSelected = index == selectedIndex
            val targetRatio = (month.targetTotal / maxTarget).toFloat().coerceIn(0.08f, 1f)
            val savedRatio = (month.savedTotal / maxTarget).toFloat().coerceIn(0f, 1f)

            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onSelectMonth(index) }
                    .padding(vertical = 4.dp)
                    .semantics {
                        contentDescription = "${month.fullName}, saved ${formatPeso(month.savedTotal)} of ${formatPeso(month.targetTotal)}"
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(108.dp)
                ) {
                    val barW = size.width * 0.72f
                    val left = (size.width - barW) / 2f
                    val targetH = size.height * targetRatio
                    val targetTop = size.height - targetH
                    val radius = CornerRadius(4.dp.toPx(), 4.dp.toPx())

                    drawRoundRect(
                        color = if (isSelected) selectedHighlight.copy(alpha = 0.25f) else trackColor,
                        topLeft = Offset(left, targetTop),
                        size = Size(barW, targetH),
                        cornerRadius = radius
                    )

                    if (savedRatio > 0f) {
                        val savedH = (size.height * savedRatio).coerceAtLeast(4.dp.toPx())
                        val savedTop = size.height - savedH
                        drawRoundRect(
                            color = if (isSelected) selectedHighlight else barColor,
                            topLeft = Offset(left, savedTop),
                            size = Size(barW, savedH),
                            cornerRadius = radius
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = month.shortName.take(1),
                    fontSize = 11.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    color = if (isSelected) selectedHighlight else MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun ChartLegendItem(color: Color, label: String, dashed: Boolean = false) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(width = 16.dp, height = 3.dp)
                .clip(RoundedCornerShape(50))
                .background(if (dashed) color.copy(alpha = 0.6f) else color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun MilestoneRow(badge: MilestoneBadge) {
    val extended = PesoJarThemeTokens.extended
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (badge.unlocked) extended.goldContainer.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (badge.unlocked) extended.goldAccent.copy(alpha = 0.35f) else extended.cardBorder
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(
                        if (badge.unlocked) extended.goldAccent.copy(alpha = 0.18f)
                        else MaterialTheme.colorScheme.surfaceVariant
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (badge.unlocked) Icons.Rounded.CheckCircle else Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = if (badge.unlocked) extended.goldAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = badge.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = badge.progressLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (badge.unlocked) extended.goldAccent else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = badge.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LinearProgressIndicator(
                    progress = { badge.progressFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(50)),
                    color = if (badge.unlocked) extended.goldAccent else MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    strokeCap = StrokeCap.Round
                )
            }
        }
    }
}
