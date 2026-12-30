package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.DailyReviewCount
import com.example.data.GradeBreakdown
import com.example.data.StatsRange
import com.example.ui.components.PearlescentSquircleBadge
import com.example.ui.theme.CardColorTheme
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LocalGradeColors
import com.example.ui.theme.LocalIsDarkTheme
import java.util.Locale

private val StatsCardShape = RoundedCornerShape(24.dp)
private val StatsCompactCardShape = RoundedCornerShape(20.dp)
private val StatsPillShape = RoundedCornerShape(999.dp)

@Composable
fun StatsScreen(viewModel: StatsViewModel) {
    val stats by viewModel.stats.collectAsStateWithLifecycle()
    val isDark = LocalIsDarkTheme.current

    var selectedRange by remember { mutableStateOf(StatsRange.SEVEN_DAYS) }
    var rangeMenuExpanded by remember { mutableStateOf(false) }

    val activeSeries = remember(stats, selectedRange) { stats.seriesFor(selectedRange) }
    val activeDaysCount = remember(activeSeries) { activeSeries.count { it.count > 0 } }
    val periodReviewSum = remember(activeSeries) { activeSeries.sumOf { it.count } }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 144.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item(key = "title", contentType = "header") {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Progress",
                        style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Your revision consistency and recall strength",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Glassy frosted hero metric cards (green-marked area!)
            item(key = "hero_metrics", contentType = "hero_metrics") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    GlassyMetricCard(
                        icon = Icons.Rounded.LocalFireDepartment,
                        palette = CardColorTheme.AMBER,
                        isDark = isDark,
                        value = "${stats.currentStreakDays}d",
                        label = "Streak",
                        sublabel = "Best ${stats.longestStreakDays}d",
                        modifier = Modifier.weight(1f)
                    )
                    GlassyMetricCard(
                        icon = Icons.Rounded.CalendarToday,
                        palette = CardColorTheme.COBALT,
                        isDark = isDark,
                        value = stats.reviewsToday.toString(),
                        label = "Today",
                        sublabel = "${stats.totalReviews} total",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item(key = "activity_chart", contentType = "chart") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = StatsCardShape,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "Activity streak",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "$activeDaysCount/${selectedRange.days} active days · $periodReviewSum review${if (periodReviewSum == 1) "" else "s"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Box {
                                Surface(
                                    shape = StatsPillShape,
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier
                                        .clip(StatsPillShape)
                                        .clickable(role = Role.DropdownList) { rangeMenuExpanded = true }
                                        .testTag("stats_range_dropdown_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(start = 14.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = selectedRange.label,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Icon(
                                            imageVector = Icons.Rounded.KeyboardArrowDown,
                                            contentDescription = "Change range",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }

                                DropdownMenu(
                                    expanded = rangeMenuExpanded,
                                    onDismissRequest = { rangeMenuExpanded = false }
                                ) {
                                    StatsRange.entries.forEach { range ->
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = range.label,
                                                    fontWeight = if (range == selectedRange) FontWeight.Bold else FontWeight.Normal,
                                                    color = if (range == selectedRange) MaterialTheme.colorScheme.primary
                                                    else MaterialTheme.colorScheme.onSurface
                                                )
                                            },
                                            onClick = {
                                                selectedRange = range
                                                rangeMenuExpanded = false
                                            },
                                            modifier = Modifier.testTag("stats_range_option_${range.days}")
                                        )
                                    }
                                }
                            }
                        }

                        ActivityRangeChart(
                            days = activeSeries,
                            range = selectedRange
                        )
                    }
                }
            }

            item(key = "overview_row_1", contentType = "compact_row") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CompactStatCard(
                        icon = Icons.AutoMirrored.Rounded.LibraryBooks,
                        label = "Decks",
                        value = stats.totalDecks.toString(),
                        modifier = Modifier.weight(1f)
                    )
                    CompactStatCard(
                        icon = Icons.Rounded.Style,
                        label = "Total cards",
                        value = stats.totalCards.toString(),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item(key = "overview_row_2", contentType = "compact_row") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CompactStatCard(
                        icon = Icons.Rounded.Schedule,
                        label = "Due now",
                        value = stats.dueNow.toString(),
                        valueColor = if (stats.dueNow > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    CompactStatCard(
                        icon = Icons.Rounded.CheckCircle,
                        label = "Mastered",
                        value = stats.masteredCards.toString(),
                        valueColor = if (stats.masteredCards > 0) EmeraldSuccess else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item(key = "accuracy", contentType = "accuracy") {
                GradeDistributionCard(
                    breakdown = stats.gradeBreakdown,
                    averageEase = stats.averageEaseFactor
                )
            }
        }
    }
}

/**
 * Glassy luminous frosted metric card (green-marked area on Progress screen).
 */
@Composable
private fun GlassyMetricCard(
    icon: ImageVector,
    palette: CardColorTheme,
    isDark: Boolean,
    value: String,
    label: String,
    sublabel: String,
    modifier: Modifier = Modifier
) {
    val titleInk = palette.onCardTitle(isDark)
    val subtitleInk = palette.onCardSubtitle(isDark)
    Box(
        modifier = modifier
            .clip(StatsCardShape)
            .background(brush = palette.glassCardBrush(isDark))
            .border(width = 1.dp, color = palette.cardBorder(isDark), shape = StatsCardShape)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PearlescentSquircleBadge(colorTheme = palette, icon = icon, size = 42.dp)
            Text(
                text = value,
                style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = titleInk
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = titleInk
                )
                Text(
                    text = sublabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = subtitleInk
                )
            }
        }
    }
}

@Composable
private fun CompactStatCard(
    icon: ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Surface(
        modifier = modifier,
        shape = StatsCompactCardShape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            Column {
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = valueColor
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ActivityRangeChart(
    days: List<DailyReviewCount>,
    range: StatsRange
) {
    val barColor = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val (maxCount, hasAnyActivity) = remember(days) {
        var max = 0
        for (d in days) {
            if (d.count > max) max = d.count
        }
        max.coerceAtLeast(1) to (max > 0)
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (!hasAnyActivity) {
            Text(
                text = "Revise a deck today to light up your streak chart.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(132.dp)
        ) {
            if (days.isEmpty()) return@Canvas
            val slotWidth = size.width / days.size
            val widthRatio = when (range) {
                StatsRange.SEVEN_DAYS -> 0.48f
                StatsRange.FOURTEEN_DAYS -> 0.56f
                StatsRange.THIRTY_DAYS -> 0.64f
            }
            val barWidth = (slotWidth * widthRatio).coerceIn(4f, 40f)
            val cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)

            days.forEachIndexed { index, item ->
                val centerX = slotWidth * index + slotWidth / 2f
                val left = centerX - barWidth / 2f

                drawRoundRect(
                    color = trackColor,
                    topLeft = Offset(left, 0f),
                    size = Size(barWidth, size.height),
                    cornerRadius = cornerRadius
                )

                if (item.count > 0) {
                    val ratio = item.count.toFloat() / maxCount.toFloat()
                    val barHeight = (size.height * ratio).coerceAtLeast(14f)
                    drawRoundRect(
                        color = barColor,
                        topLeft = Offset(left, size.height - barHeight),
                        size = Size(barWidth, barHeight),
                        cornerRadius = cornerRadius
                    )
                }
            }
        }

        when (range) {
            StatsRange.SEVEN_DAYS -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    days.forEach { item ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = item.count.toString(),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (item.count > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = item.dayLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            StatsRange.FOURTEEN_DAYS, StatsRange.THIRTY_DAYS -> {
                val labelIndexes = remember(days.size, range) {
                    if (days.isEmpty()) emptySet()
                    else {
                        val step = if (range == StatsRange.FOURTEEN_DAYS) 3 else 6
                        val set = mutableSetOf<Int>()
                        var idx = 0
                        while (idx < days.size) {
                            set.add(idx)
                            idx += step
                        }
                        set.add(days.lastIndex)
                        set
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    days.forEachIndexed { index, item ->
                        if (index in labelIndexes) {
                            Text(
                                text = item.dayLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (item.count > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GradeDistributionCard(
    breakdown: GradeBreakdown,
    averageEase: Double
) {
    val gradeColors = LocalGradeColors.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = StatsCardShape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Recall accuracy",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Ease ${String.format(Locale.US, "%.2f", averageEase)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (breakdown.total > 0) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(12.dp)
                        .clip(RoundedCornerShape(999.dp))
                ) {
                    listOf(
                        breakdown.again to gradeColors.again,
                        breakdown.hard to gradeColors.hard,
                        breakdown.good to gradeColors.good,
                        breakdown.easy to gradeColors.easy
                    ).filter { it.first > 0 }.forEach { (count, color) ->
                        Box(
                            modifier = Modifier
                                .weight(count.toFloat())
                                .fillMaxSize()
                                .background(color)
                        )
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(12.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                GradeLegendItem("Forgot", breakdown.again, gradeColors.again)
                GradeLegendItem("Hard", breakdown.hard, gradeColors.hard)
                GradeLegendItem("Got it", breakdown.good, gradeColors.good)
                GradeLegendItem("Easy", breakdown.easy, gradeColors.easy)
            }
        }
    }
}

@Composable
private fun GradeLegendItem(label: String, count: Int, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(StatsPillShape)
                .background(color)
        )
        Text(
            text = "$label $count",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
