package com.example.thunder

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private val TodayAccent = Color(0xFFFFD700)
private val CellBg      = Color(0xFF2A2A2A)
private val LeftColBg   = Color(0xFF1A1A1A)

private val LEFT_COL_W = 130.dp
private val DAY_COL_W  = 36.dp
private val ROW_H      = 48.dp

@Composable
fun HabitTableScreen(viewModel: HabitViewModel) {
    val habits     by viewModel.activeHabits.collectAsState()
    val rawLogs    by viewModel.logsThisMonth.collectAsState()
    val streaks    by viewModel.streakMap.collectAsState()
    val categories by viewModel.categories.collectAsState()

    val today       = LocalDate.now()
    val daysInMonth = today.lengthOfMonth()
    val monthLabel  = today.month.getDisplayName(TextStyle.FULL, Locale.getDefault()) + " ${today.year}"
    val logMap      = remember(rawLogs) { viewModel.buildLogMap(rawLogs) }
    val hScroll     = rememberScrollState()

    Column(modifier = Modifier.fillMaxSize().background(Color(0xFF121212))) {
        Text(
            text       = monthLabel,
            color      = Color.White,
            fontSize   = 20.sp,
            fontWeight = FontWeight.Bold,
            modifier   = Modifier.padding(start = 16.dp, top = 14.dp, bottom = 6.dp)
        )

        // ── Header ────────────────────────────────────────────────────────────
        Row(
            modifier          = Modifier.fillMaxWidth().height(ROW_H).background(Color(0xFF121212)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.width(LEFT_COL_W).fillMaxHeight().background(LeftColBg))
            Row(modifier = Modifier.horizontalScroll(hScroll)) {
                for (day in 1..daysInMonth) {
                    val date     = today.withDayOfMonth(day)
                    val isToday  = date == today
                    val isFuture = date > today
                    val letter   = date.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.getDefault())
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier            = Modifier.width(DAY_COL_W).fillMaxHeight()
                    ) {
                        Text(
                            text      = letter,
                            fontSize  = 8.sp,
                            color     = when {
                                isToday  -> TodayAccent
                                isFuture -> Color(0xFF444444)
                                else     -> Color(0xFF666666)
                            },
                            textAlign = TextAlign.Center
                        )
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier         = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(if (isToday) TodayAccent else Color.Transparent)
                        ) {
                            Text(
                                text       = "$day",
                                fontSize   = 10.sp,
                                fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                                color      = when {
                                    isToday  -> Color.Black
                                    isFuture -> Color(0xFF444444)
                                    else     -> Color.LightGray
                                },
                                textAlign  = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = Color(0xFF333333), thickness = 0.5.dp)

        if (habits.isEmpty()) {
            EmptyHint()
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(habits, key = { it.id }) { habit ->
                    val catColor = viewModel.categoryColorByName(habit.category, categories)
                    HabitRow(
                        habit       = habit,
                        today       = today,
                        daysInMonth = daysInMonth,
                        logMap      = logMap,
                        streak      = streaks[habit.id] ?: 0,
                        catColor    = catColor,
                        hScroll     = hScroll,
                        onToggle    = { date -> viewModel.toggleDay(habit, date) }
                    )
                    HorizontalDivider(color = Color(0xFF222222), thickness = 0.5.dp)
                }
                item { Spacer(Modifier.height(80.dp)) }
            }
        }
    }
}

@Composable
private fun HabitRow(
    habit:       Habit,
    today:       LocalDate,
    daysInMonth: Int,
    logMap:      Map<String, HabitLog>,
    streak:      Int,
    catColor:    Color,
    hScroll:     ScrollState,
    onToggle:    (LocalDate) -> Unit
) {
    val fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd")
    Row(
        modifier          = Modifier.fillMaxWidth().height(ROW_H),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .width(LEFT_COL_W)
                .fillMaxHeight()
                .background(LeftColBg)
                .padding(horizontal = 10.dp),
            verticalAlignment     = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(catColor))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text       = habit.title,
                    color      = Color.White,
                    fontSize   = 11.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines   = 1,
                    overflow   = TextOverflow.Ellipsis
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("${habit.xpWeight} XP", color = catColor.copy(alpha = 0.8f), fontSize = 9.sp)
                    if (streak > 0) Text("🔥$streak", fontSize = 9.sp, color = TodayAccent)
                }
            }
        }

        Row(modifier = Modifier.horizontalScroll(hScroll)) {
            for (day in 1..daysInMonth) {
                val date     = today.withDayOfMonth(day)
                val key      = "${habit.id}|${date.format(fmt)}"
                val checked  = logMap[key]?.isChecked == true
                val isFuture = date > today
                DayCell(
                    checked  = checked,
                    isFuture = isFuture,
                    isToday  = date == today,
                    color    = catColor,
                    onClick  = { if (!isFuture) onToggle(date) }
                )
            }
        }
    }
}

@Composable
private fun DayCell(checked: Boolean, isFuture: Boolean, isToday: Boolean, color: Color, onClick: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .width(DAY_COL_W)
            .fillMaxHeight()
            .padding(2.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(when { checked -> color.copy(alpha = 0.22f); isFuture -> Color.Transparent; else -> CellBg })
            .then(if (isToday && !checked) Modifier.border(0.7.dp, TodayAccent.copy(alpha = 0.5f), RoundedCornerShape(5.dp)) else Modifier)
            .clickable(enabled = !isFuture, onClick = onClick)
    ) {
        when {
            checked   -> Text("✓", color = color, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            !isFuture -> Box(modifier = Modifier.size(3.dp).clip(CircleShape).background(Color(0xFF555555)))
        }
    }
}

@Composable
private fun EmptyHint() {
    Column(
        modifier            = Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("No habits yet", color = Color.Gray, fontSize = 18.sp)
        Spacer(Modifier.height(8.dp))
        Text("Head to Manage Habits to add your first one", color = Color(0xFF555555), fontSize = 13.sp, textAlign = TextAlign.Center)
    }
}
