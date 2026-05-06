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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

private val Gold = Color(0xFFFFD700)
private val NeonGreen = Color(0xFF39FF14)

@Composable
fun StatsScreen(viewModel: HabitViewModel) {
    val categories by viewModel.categories.collectAsState()
    val allTimeXp  by viewModel.allTimeXpMap.collectAsState()
    val thisWeekXp by viewModel.thisWeekXpMap.collectAsState()
    val lastWeekXp by viewModel.lastWeekXpMap.collectAsState()

    Column(
        modifier            = Modifier
            .fillMaxSize()
            .background(Color(0xFF121212))
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("The Golden Triad", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Text(
            "All-time XP  ·  ${categories.size} categories",
            color    = Color.Gray,
            fontSize = 13.sp,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        if (categories.isEmpty()) {
            Text("Add categories in Manage Habits", color = Color.Gray)
        } else {
            // ── All-time radar ────────────────────────────────────────────
            RadarChart(categories = categories, xpMap = allTimeXp, sizeDp = 320, showLabels = true)

            Spacer(Modifier.height(12.dp))

            categories.forEach { cat ->
                val xp    = allTimeXp[cat.name] ?: 0
                val color = parseHexColor(cat.colorHex)
                XpRow(cat.name, xp, color)
            }

            Spacer(Modifier.height(28.dp))
            HorizontalDivider(color = Color(0xFF2A2A2A))
            Spacer(Modifier.height(20.dp))

            // ── Weekly comparison ─────────────────────────────────────────
            Text("Weekly Comparison", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.padding(vertical = 8.dp)
            ) {
                LegendDot(NeonGreen, "This week")
                LegendDot(Gold,      "Last week")
            }

            DualRadarChart(categories = categories, thisWeekXp = thisWeekXp, lastWeekXp = lastWeekXp, sizeDp = 280)

            Spacer(Modifier.height(16.dp))

            categories.forEach { cat ->
                val tw    = thisWeekXp[cat.name] ?: 0
                val lw    = lastWeekXp[cat.name] ?: 0
                val delta = viewModel.xpDeltaPercent(tw, lw)
                DeltaRow(cat = cat, thisWeek = tw, lastWeek = lw, delta = delta)
                Spacer(Modifier.height(6.dp))
            }
        }

        Spacer(Modifier.height(80.dp))
    }
}

// ── All-time radar ────────────────────────────────────────────────────────────

@Composable
private fun RadarChart(
    categories: List<Category>,
    xpMap:      Map<String, Int>,
    sizeDp:     Int,
    showLabels: Boolean
) {
    val n = categories.size
    if (n < 2) return

    val maxXp = (xpMap.values.maxOrNull() ?: 1).coerceAtLeast(1)
    val scale = maxXp * 1.2f

    Box(modifier = Modifier.size(sizeDp.dp)) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx   = size.width  / 2f
            val cy   = size.height / 2f
            val maxR = min(size.width, size.height) / 2.4f

            val outerVerts = vertices(n, cx, cy, maxR)

            // Concentric guide rings
            listOf(0.25f, 0.5f, 0.75f, 1f).forEach { frac ->
                val ring = vertices(n, cx, cy, maxR * frac)
                drawNgon(ring, Color(if (frac == 1f) 0xFF444444 else 0xFF2A2A2A),
                    strokePx = (if (frac == 1f) 1.5f else 0.7f).dp.toPx())
            }
            // Spokes
            outerVerts.forEach { v -> drawLine(Color(0xFF333333), Offset(cx, cy), v, 0.7f.dp.toPx()) }

            // Data points
            val dataPoints = categories.mapIndexed { i, cat ->
                val xp = (xpMap[cat.name] ?: 0).toFloat()
                val r  = (xp / scale) * maxR
                val a  = angle(i, n)
                Offset(cx + r * cos(a), cy + r * sin(a))
            }

            // Fill + colored edges
            drawNgon(dataPoints, Color(0x22BC13FE))
            for (i in dataPoints.indices) {
                val j = (i + 1) % dataPoints.size
                drawLine(parseHexColor(categories[i].colorHex), dataPoints[i], dataPoints[j], 2.5f.dp.toPx())
            }
            dataPoints.forEachIndexed { i, pt ->
                drawCircle(parseHexColor(categories[i].colorHex), 5f.dp.toPx(), pt)
            }

            // Labels
            if (showLabels) {
                val paint = android.graphics.Paint().apply {
                    color     = android.graphics.Color.WHITE
                    typeface  = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
                    textSize  = 28f
                    textAlign = android.graphics.Paint.Align.CENTER
                }
                val sub = android.graphics.Paint().apply {
                    textSize  = 22f
                    textAlign = android.graphics.Paint.Align.CENTER
                }
                categories.forEachIndexed { i, cat ->
                    val a  = angle(i, n)
                    val lx = cx + (maxR + 44f) * cos(a)
                    val ly = cy + (maxR + 44f) * sin(a)
                    val xp = xpMap[cat.name] ?: 0
                    val c  = parseHexColor(cat.colorHex)
                    sub.color = android.graphics.Color.argb(
                        (c.alpha * 255).toInt(),
                        (c.red   * 255).toInt(),
                        (c.green * 255).toInt(),
                        (c.blue  * 255).toInt()
                    )
                    drawContext.canvas.nativeCanvas.apply {
                        drawText(cat.name.uppercase(), lx, ly - 6f, paint)
                        drawText("$xp XP", lx, ly + 16f, sub)
                    }
                }
            }
        }
    }
}

// ── Dual radar ────────────────────────────────────────────────────────────────

@Composable
private fun DualRadarChart(
    categories: List<Category>,
    thisWeekXp: Map<String, Int>,
    lastWeekXp: Map<String, Int>,
    sizeDp:     Int
) {
    val n = categories.size
    if (n < 2) return

    val weekMax = ((thisWeekXp.values + lastWeekXp.values).maxOrNull() ?: 1).coerceAtLeast(1)
    val scale   = weekMax * 1.2f

    Box(modifier = Modifier.size(sizeDp.dp)) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx   = size.width  / 2f
            val cy   = size.height / 2f
            val maxR = min(size.width, size.height) / 2.5f

            val outerVerts = vertices(n, cx, cy, maxR)
            drawNgon(outerVerts, Color(0xFF333333), strokePx = 1f.dp.toPx())
            outerVerts.forEach { v -> drawLine(Color(0xFF2A2A2A), Offset(cx, cy), v, 0.8f.dp.toPx()) }

            fun dataPoints(map: Map<String, Int>): List<Offset> =
                categories.mapIndexed { i, cat ->
                    val xp = (map[cat.name] ?: 0).toFloat()
                    val r  = (xp / scale) * maxR
                    val a  = angle(i, n)
                    Offset(cx + r * cos(a), cy + r * sin(a))
                }

            // Last week — gold
            val lwPts = dataPoints(lastWeekXp)
            drawNgon(lwPts, Gold.copy(alpha = 0.12f))
            drawNgon(lwPts, Gold, strokePx = 1.5f.dp.toPx())

            // This week — green
            val twPts = dataPoints(thisWeekXp)
            drawNgon(twPts, NeonGreen.copy(alpha = 0.12f))
            drawNgon(twPts, NeonGreen, strokePx = 2f.dp.toPx())

            // Short axis labels
            val paint = android.graphics.Paint().apply {
                color     = android.graphics.Color.WHITE
                typeface  = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
                textSize  = 24f
                textAlign = android.graphics.Paint.Align.CENTER
            }
            categories.forEachIndexed { i, cat ->
                val a  = angle(i, n)
                val lx = cx + (maxR + 30f) * cos(a)
                val ly = cy + (maxR + 30f) * sin(a)
                drawContext.canvas.nativeCanvas.drawText(cat.name.take(3).uppercase(), lx, ly + 8f, paint)
            }
        }
    }
}

// ── Geometry ──────────────────────────────────────────────────────────────────

private fun angle(i: Int, n: Int): Float =
    Math.toRadians(270.0 + (360.0 / n) * i).toFloat()

private fun vertices(n: Int, cx: Float, cy: Float, r: Float): List<Offset> =
    (0 until n).map { i -> val a = angle(i, n); Offset(cx + r * cos(a), cy + r * sin(a)) }

private fun DrawScope.drawNgon(pts: List<Offset>, color: Color, strokePx: Float? = null) {
    if (pts.size < 2) return
    val path = Path().apply {
        moveTo(pts[0].x, pts[0].y)
        for (i in 1 until pts.size) lineTo(pts[i].x, pts[i].y)
        close()
    }
    if (strokePx == null) drawPath(path, color)
    else drawPath(path, color, style = Stroke(strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

// ── Small composables ─────────────────────────────────────────────────────────

@Composable
private fun XpRow(label: String, xp: Int, color: Color) {
    Row(
        modifier              = Modifier.fillMaxWidth().padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = color, fontSize = 13.sp)
        Text("$xp XP", color = Color.LightGray, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun DeltaRow(cat: Category, thisWeek: Int, lastWeek: Int, delta: Int) {
    val color      = parseHexColor(cat.colorHex)
    val isPos      = delta >= 0
    val deltaColor = if (isPos) NeonGreen else Color(0xFFFF4444)
    val sign       = if (isPos) "+" else ""
    val verdict    = when {
        delta >= 20  -> "Leveled up! 🚀"
        delta >= 0   -> "Holding strong 💪"
        delta >= -20 -> "Slipping ⚠️"
        else         -> "Dropped 📉"
    }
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
            Text(cat.name, color = color, fontWeight = FontWeight.Medium, fontSize = 13.sp)
            Text(verdict, color = Color.Gray, fontSize = 11.sp)
        }
        Column(horizontalAlignment = Alignment.End) {
            Text("$sign$delta%", color = deltaColor, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Text("$thisWeek vs $lastWeek XP", color = Color.Gray, fontSize = 10.sp)
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(
        verticalAlignment     = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(color))
        Text(label, color = Color.Gray, fontSize = 12.sp)
    }
}
