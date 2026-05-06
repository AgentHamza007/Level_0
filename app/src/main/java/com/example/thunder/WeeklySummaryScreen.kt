package com.example.thunder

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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Gold = Color(0xFFFFD700)

@Composable
fun WeeklySummaryScreen(viewModel: HabitViewModel) {

    val categories      by viewModel.categories.collectAsState()
    val thisWeekXp      by viewModel.thisWeekXpMap.collectAsState()
    val lastWeekXp      by viewModel.lastWeekXpMap.collectAsState()
    val completionRates by viewModel.weekCompletionRates.collectAsState()
    val streaks         by viewModel.streakMap.collectAsState()
    val habits          by viewModel.activeHabits.collectAsState()
    val history         by viewModel.weekSnapshots.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF121212))
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Text(
            "This Week",
            color      = Color.White,
            fontSize   = 22.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            viewModel.weekDisplayLabel(),
            color    = Color.Gray,
            fontSize = 13.sp,
            modifier = Modifier.padding(bottom = 20.dp)
        )

        // ── One stat card per category ─────────────────────────────────────
        categories.forEach { cat ->
            val color      = parseHexColor(cat.colorHex)
            val tw         = thisWeekXp[cat.name] ?: 0
            val lw         = lastWeekXp[cat.name] ?: 0
            val delta      = viewModel.xpDeltaPercent(tw, lw)
            val completion = completionRates[cat.name] ?: 0f

            StatCard(
                label      = cat.name,
                color      = color,
                thisWeekXp = tw,
                lastWeekXp = lw,
                delta      = delta,
                completion = completion
            )
            Spacer(Modifier.height(10.dp))
        }

        // ── Streak leaderboard ─────────────────────────────────────────────
        val activeStreaks = habits
            .map { it to (streaks[it.id] ?: 0) }
            .filter { (_, s) -> s > 0 }
            .sortedByDescending { (_, s) -> s }

        if (activeStreaks.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Text("🔥 Current Streaks", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))

            activeStreaks.forEach { (habit, streak) ->
                val color = viewModel.categoryColorByName(habit.category, categories)
                StreakRow(habit = habit, streak = streak, color = color)
                Spacer(Modifier.height(6.dp))
            }
        }

        // ── Save snapshot ──────────────────────────────────────────────────
        Spacer(Modifier.height(16.dp))
        Button(
            onClick  = { viewModel.saveWeekSnapshot() },
            modifier = Modifier.fillMaxWidth(),
            shape    = RoundedCornerShape(10.dp),
            colors   = ButtonDefaults.buttonColors(containerColor = Color(0xFFBC13FE))
        ) {
            Text("Save Week Snapshot", color = Color.White, fontWeight = FontWeight.Bold)
        }

        // ── History ────────────────────────────────────────────────────────
        if (history.isNotEmpty()) {
            Spacer(Modifier.height(20.dp))
            Text("Past Weeks", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            history.take(8).forEach { snap ->
                HistoryCard(snap = snap, categories = categories)
                Spacer(Modifier.height(8.dp))
            }
        }

        Spacer(Modifier.height(80.dp))
    }
}

// ── Stat card ──────────────────────────────────────────────────────────────────

@Composable
private fun StatCard(
    label:      String,
    color:      Color,
    thisWeekXp: Int,
    lastWeekXp: Int,
    delta:      Int,
    completion: Float
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape    = RoundedCornerShape(12.dp),
        colors   = CardDefaults.cardColors(containerColor = Color(0xFF1E1E1E))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier              = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment     = Alignment.CenterVertically
            ) {
                Text(label, color = color, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                DeltaBadge(delta)
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier              = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                XpPill("This week", thisWeekXp, color, Modifier.weight(1f))
                XpPill("Last week", lastWeekXp, Color.Gray, Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
            Text(
                "Completion: ${(completion * 100).toInt()}%",
                color    = Color.Gray,
                fontSize = 11.sp,
                modifier = Modifier.padding(bottom = 4.dp)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color(0xFF333333))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(completion.coerceIn(0f, 1f))
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(3.dp))
                        .background(color)
                )
            }
        }
    }
}

@Composable
private fun XpPill(label: String, xp: Int, color: Color, modifier: Modifier) {
    Column(
        modifier            = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF2A2A2A))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("$xp", color = color, fontWeight = FontWeight.Bold, fontSize = 18.sp)
        Text("$label XP", color = Color.Gray, fontSize = 10.sp)
    }
}

@Composable
private fun DeltaBadge(delta: Int) {
    val isPos = delta >= 0
    val bg    = if (isPos) Color(0xFF1A3A1A) else Color(0xFF3A1A1A)
    val color = if (isPos) Color(0xFF39FF14)  else Color(0xFFFF4444)
    val sign  = if (isPos) "+" else ""
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(bg)
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text("$sign$delta%", color = color, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun StreakRow(habit: Habit, streak: Int, color: Color) {
    Row(
        modifier          = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF1E1E1E))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text(habit.title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            Text(habit.category, color = color, fontSize = 11.sp)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("🔥", fontSize = 16.sp)
            Text(
                "$streak day${if (streak != 1) "s" else ""}",
                color      = Gold,
                fontWeight = FontWeight.Bold,
                fontSize   = 14.sp
            )
        }
    }
}

@Composable
private fun HistoryCard(snap: PeriodSnapshot, categories: List<Category>) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape    = RoundedCornerShape(10.dp),
        colors   = CardDefaults.cardColors(containerColor = Color(0xFF181818))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(snap.periodKey, color = Color.Gray, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(8.dp))

            // Show Physique / Intelligence / Spirituality from snapshot
            // For future snapshots we can store full JSON — for now show the 3 defaults
            val entries = listOf(
                Triple("Physique",     snap.physiqueXp,     categories.find { it.name == "Physique" }),
                Triple("Intelligence", snap.intelligenceXp, categories.find { it.name == "Intelligence" }),
                Triple("Spirituality", snap.spiritualityXp, categories.find { it.name == "Spirituality" })
            )
            Row(
                modifier              = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                entries.forEach { (label, xp, cat) ->
                    val color = cat?.let { parseHexColor(it.colorHex) } ?: Color.Gray
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("$xp", color = color, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text(label.take(5), color = Color.Gray, fontSize = 9.sp)
                    }
                }
            }
        }
    }
}
