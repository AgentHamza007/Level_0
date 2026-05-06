package com.example.thunder

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Gold      = Color(0xFFFFD700)
private val NeonGreen = Color(0xFF39FF14)

@Composable
fun ReportsScreen(viewModel: HabitViewModel) {

    val habits          by viewModel.activeHabits.collectAsState()
    val categories      by viewModel.categories.collectAsState()
    val dailyCounts     by viewModel.dailyCheckCounts.collectAsState()
    val habitCounts     by viewModel.monthlyHabitCounts.collectAsState()
    val monthlyXp       by viewModel.monthlyXpMap.collectAsState()
    val completionRate  by viewModel.monthCompletionRate.collectAsState()
    val streaks         by viewModel.streakMap.collectAsState()
    val longestStreaks  by viewModel.longestStreakMap.collectAsState()

    val daysInMonth     = viewModel.daysInCurrentMonth()
    val monthLabel      = viewModel.currentMonthLabel()
    val (rankEmoji, rankName) = viewModel.monthRank(completionRate)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF121212))
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {

        // ── Header ────────────────────────────────────────────────────────────
        Text(monthLabel, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Text("Monthly Report", color = Color.Gray, fontSize = 13.sp,
            modifier = Modifier.padding(bottom = 20.dp))

        // ── Rank badge ────────────────────────────────────────────────────────
        RankBadge(
            emoji      = rankEmoji,
            rank       = rankName,
            rate       = completionRate
        )

        Spacer(Modifier.height(20.dp))

        // ── Daily bar chart ───────────────────────────────────────────────────
        ReportSection("Daily Completions") {
            if (dailyCounts.isEmpty()) {
                Text("No data yet this month", color = Color.Gray, fontSize = 13.sp,
                    modifier = Modifier.padding(vertical = 12.dp))
            } else {
                DailyBarChart(
                    dailyCounts = dailyCounts,
                    daysInMonth = daysInMonth,
                    totalHabits = habits.size
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        // ── Category breakdown ────────────────────────────────────────────────
        if (categories.isNotEmpty()) {
            ReportSection("Category Breakdown") {
                categories.forEach { cat ->
                    val xp    = monthlyXp[cat.name] ?: 0
                    val color = parseHexColor(cat.colorHex)
                    val habitsInCat = habits.filter { it.category == cat.name }
                    val possible    = habitsInCat.size * daysInMonth.coerceAtLeast(1)
                    val actual      = habitsInCat.sumOf { habitCounts[it.id] ?: 0 }
                    val rate        = if (possible > 0) actual.toFloat() / possible else 0f

                    CategoryBreakdownRow(
                        name       = cat.name,
                        color      = color,
                        xp         = xp,
                        rate       = rate,
                        habitCount = habitsInCat.size
                    )
                    Spacer(Modifier.height(8.dp))
                }
            }
            Spacer(Modifier.height(16.dp))
        }

        // ── Per-habit stats ───────────────────────────────────────────────────
        if (habits.isNotEmpty()) {
            ReportSection("Habit Stats") {
                habits.forEach { habit ->
                    val color     = viewModel.colorForCategory(habit.category, categories)
                    val checks    = habitCounts[habit.id] ?: 0
                    val rate      = checks.toFloat() / daysInMonth
                    val curStreak = streaks[habit.id] ?: 0
                    val maxStreak = longestStreaks[habit.id] ?: 0

                    HabitStatRow(
                        habit     = habit,
                        color     = color,
                        checks    = checks,
                        days      = daysInMonth,
                        rate      = rate,
                        curStreak = curStreak,
                        maxStreak = maxStreak
                    )
                    Spacer(Modifier.height(8.dp))
                }
            }
        }

        Spacer(Modifier.height(80.dp))
    }
}

// ── Rank badge ────────────────────────────────────────────────────────────────

@Composable
private fun RankBadge(emoji: String, rank: String, rate: Float) {
    val pct       = (rate * 100).toInt()
    val rankColor = when {
        rate >= 0.90f -> Gold
        rate >= 0.75f -> Color(0xFF00E5FF)
        rate >= 0.60f -> NeonGreen
        rate >= 0.45f -> Color(0xFFFFAB40)
        else          -> Color.Gray
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape    = RoundedCornerShape(16.dp),
        colors   = CardDefaults.cardColors(containerColor = Color(0xFF1E1E1E))
    ) {
        Row(
            modifier              = Modifier.padding(20.dp),
            verticalAlignment     = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Big emoji
            Box(
                contentAlignment = Alignment.Center,
                modifier         = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(rankColor.copy(alpha = 0.15f))
            ) {
                Text(emoji, fontSize = 32.sp)
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(rank, color = rankColor, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text("$pct% overall completion this month", color = Color.Gray, fontSize = 13.sp)
                Spacer(Modifier.height(8.dp))
                // Overall progress bar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color(0xFF333333))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(rate.coerceIn(0f, 1f))
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(3.dp))
                            .background(rankColor)
                    )
                }
            }
        }
    }
}

// ── Daily bar chart ───────────────────────────────────────────────────────────

@Composable
private fun DailyBarChart(
    dailyCounts: Map<Int, Int>,
    daysInMonth: Int,
    totalHabits: Int
) {
    val maxCount = maxOf(dailyCounts.values.maxOrNull() ?: 1, totalHabits, 1)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(120.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF1A1A1A))
            .padding(horizontal = 8.dp, vertical = 8.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val barW    = (size.width - 4f) / daysInMonth
            val maxBarH = size.height - 20f  // leave room for day labels at bottom

            for (day in 1..daysInMonth) {
                val count    = dailyCounts[day] ?: 0
                val rate     = if (totalHabits > 0) count.toFloat() / totalHabits else 0f
                val barH     = (count.toFloat() / maxCount) * maxBarH
                val barColor = when {
                    rate >= 0.75f -> NeonGreen
                    rate >= 0.40f -> Gold
                    count > 0     -> Color(0xFFFF6B35)
                    else          -> Color(0xFF2A2A2A)
                }

                val left = (day - 1) * barW + 1f
                val top  = maxBarH - barH

                drawRoundRect(
                    color       = barColor,
                    topLeft     = Offset(left, top),
                    size        = Size(barW - 2f, barH.coerceAtLeast(2f)),
                    cornerRadius = CornerRadius(3f)
                )

                // Day number label every 5 days
                if (day == 1 || day % 5 == 0 || day == daysInMonth) {
                    val paint = android.graphics.Paint().apply {
                        color     = android.graphics.Color.GRAY
                        textSize  = 20f
                        textAlign = android.graphics.Paint.Align.CENTER
                    }
                    drawContext.canvas.nativeCanvas.drawText(
                        "$day",
                        left + (barW / 2f),
                        size.height - 2f,
                        paint
                    )
                }
            }
        }
    }

    // Legend
    Spacer(Modifier.height(8.dp))
    Row(
        modifier              = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        LegendChip(NeonGreen,         "≥75%")
        LegendChip(Gold,              "40-74%")
        LegendChip(Color(0xFFFF6B35), "<40%")
    }
}

@Composable
private fun LegendChip(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
        Text(label, color = Color.Gray, fontSize = 10.sp)
    }
}

// ── Category breakdown row ────────────────────────────────────────────────────

@Composable
private fun CategoryBreakdownRow(
    name:       String,
    color:      Color,
    xp:         Int,
    rate:       Float,
    habitCount: Int
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF1E1E1E))
            .padding(12.dp)
    ) {
        Row(
            modifier              = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment     = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(color))
                Text(name, color = Color.White, fontWeight = FontWeight.Medium)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("$xp XP", color = color, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Text("${(rate * 100).toInt()}%", color = Color.Gray, fontSize = 13.sp)
            }
        }
        Spacer(Modifier.height(6.dp))
        Text("$habitCount habit${if (habitCount != 1) "s" else ""}", color = Color.Gray, fontSize = 11.sp)
        Spacer(Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(Color(0xFF333333))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(rate.coerceIn(0f, 1f))
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(3.dp))
                    .background(color)
            )
        }
    }
}

// ── Per-habit stat row ────────────────────────────────────────────────────────

@Composable
private fun HabitStatRow(
    habit:     Habit,
    color:     Color,
    checks:    Int,
    days:      Int,
    rate:      Float,
    curStreak: Int,
    maxStreak: Int
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape    = RoundedCornerShape(10.dp),
        colors   = CardDefaults.cardColors(containerColor = Color(0xFF1E1E1E))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier              = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment     = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment     = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier              = Modifier.weight(1f)
                ) {
                    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
                    Text(
                        habit.title,
                        color      = Color.White,
                        fontWeight = FontWeight.Medium,
                        maxLines   = 1,
                        overflow   = TextOverflow.Ellipsis
                    )
                }
                Text(
                    "$checks / $days days",
                    color    = Color.Gray,
                    fontSize = 12.sp
                )
            }

            Spacer(Modifier.height(6.dp))

            // Completion mini-bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color(0xFF2A2A2A))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(rate.coerceIn(0f, 1f))
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(2.dp))
                        .background(color)
                )
            }

            Spacer(Modifier.height(8.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                StatChip(label = "${(rate * 100).toInt()}%",   sub = "completion", color = color)
                StatChip(label = "🔥 $curStreak",               sub = "current streak", color = Gold)
                StatChip(label = "⚡ $maxStreak",               sub = "best streak",    color = Color(0xFF00E5FF))
            }
        }
    }
}

@Composable
private fun StatChip(label: String, sub: String, color: Color) {
    Column {
        Text(label, color = color, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        Text(sub,   color = Color.Gray, fontSize = 9.sp)
    }
}

// ── Section wrapper ───────────────────────────────────────────────────────────

@Composable
private fun ReportSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column {
        Text(title, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 10.dp))
        content()
    }
}
