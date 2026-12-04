package com.cineasy.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val WEEK = listOf("L", "M", "M", "G", "V", "S", "D")
fun weekdayLetter(epochDay: Long): String = WEEK[((epochDay + 3) % 7).toInt()]

/** Anello: quanta parte del corso hai imparato. */
@Composable
fun ProgressRing(done: Int, total: Int, size: Dp = 96.dp) {
    val frac = if (total == 0) 0f else done.toFloat() / total
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size)) {
            val w = 10.dp.toPx()
            val inset = w / 2
            val arcSize = Size(this.size.width - w, this.size.height - w)
            drawArc(Ancient.Mist, 0f, 360f, false, Offset(inset, inset), arcSize, style = Stroke(w))
            drawArc(Ancient.ChartMain, -90f, 360f * frac, false, Offset(inset, inset), arcSize,
                style = Stroke(w, cap = StrokeCap.Round))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("$done", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Ancient.Ink)
            Text("/ $total", fontSize = 12.sp, color = Ancient.InkSoft)
        }
    }
}

/** Barra di precisione: etichetta e percentuale in inchiostro, il colore solo sulla barra. */
@Composable
fun Gauge(label: String, zh: String, value: Float?, color: Color, detail: String = "") {
    Column(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text("$label · $zh", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Ancient.Ink)
            Spacer(Modifier.weight(1f))
            Text(value?.let { "${(it * 100).toInt()}%" } ?: "—", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Ancient.Ink)
        }
        Canvas(Modifier.fillMaxWidth().height(12.dp)) {
            val r = CornerRadius(size.height / 2)
            drawRoundRect(Ancient.Mist, cornerRadius = r)
            if (value != null && value > 0f) drawRoundRect(color, size = Size(size.width * value, size.height), cornerRadius = r)
        }
        if (detail.isNotEmpty()) Text(detail, fontSize = 12.sp, color = Ancient.InkSoft)
    }
}

/** Risposte al giorno, ultimi N giorni. Tocca una barra per leggerne il valore. */
@Composable
fun DailyBars(values: List<Int>, today: Long) {
    var sel by remember(values) { mutableStateOf(values.lastIndex) }
    val max = maxOf(1, values.maxOrNull() ?: 0)
    Column(Modifier.fillMaxWidth()) {
        Canvas(
            Modifier.fillMaxWidth().height(96.dp).pointerInput(values) {
                detectTapGestures { o -> sel = (o.x / (size.width.toFloat() / values.size)).toInt().coerceIn(0, values.lastIndex) }
            }
        ) {
            val slot = size.width / values.size
            val bw = slot - 2.dp.toPx() * 2
            val base = size.height
            drawLine(Ancient.Mist, Offset(0f, base), Offset(size.width, base), 1.dp.toPx())
            values.forEachIndexed { i, v ->
                if (v == 0) return@forEachIndexed
                val h = (size.height - 4.dp.toPx()) * v / max
                val x = i * slot + 2.dp.toPx()
                val c = if (i == sel) Ancient.ChartMain else Ancient.ChartMain.copy(alpha = 0.55f)
                val r = 4.dp.toPx()
                drawRoundRect(c, Offset(x, base - h), Size(bw, h), CornerRadius(r))
                if (h > r) drawRect(c, Offset(x, base - r), Size(bw, r))   // base dritta, cima arrotondata
            }
        }
        Row(Modifier.fillMaxWidth()) {
            values.indices.forEach { i ->
                Text(weekdayLetter(today - values.lastIndex + i), Modifier.weight(1f), fontSize = 10.sp,
                    color = if (i == sel) Ancient.Ink else Ancient.InkSoft,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            }
        }
        val dayLabel = if (sel == values.lastIndex) "Oggi · 今天" else "${values.lastIndex - sel} giorni fa"
        Text("$dayLabel: ${values.getOrElse(sel) { 0 }} risposte · 回答", fontSize = 13.sp, color = Ancient.InkSoft)
    }
}

/** Punteggi degli ultimi test (0..100). */
@Composable
fun TestLine(scores: List<Int>) {
    if (scores.isEmpty()) {
        Text("Ancora nessun test · 还没有测验", fontSize = 13.sp, color = Ancient.InkSoft); return
    }
    Canvas(Modifier.fillMaxWidth().height(72.dp)) {
        val pad = 6.dp.toPx()
        fun pt(i: Int, v: Int) = Offset(
            if (scores.size == 1) size.width / 2 else pad + (size.width - 2 * pad) * i / (scores.size - 1),
            pad + (size.height - 2 * pad) * (1 - v / 100f))
        listOf(50, 100).forEach { g -> drawLine(Ancient.Mist, Offset(0f, pt(0, g).y), Offset(size.width, pt(0, g).y), 1.dp.toPx()) }
        val path = Path()
        scores.forEachIndexed { i, v -> val p = pt(i, v); if (i == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y) }
        drawPath(path, Ancient.ChartScritto, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
        scores.forEachIndexed { i, v ->
            val p = pt(i, v)
            drawCircle(Ancient.Paper, 5.dp.toPx(), p)
            drawCircle(Ancient.ChartScritto, 4.dp.toPx(), p)
        }
    }
    Text("Ultimo test · 最近: ${scores.last()}%   ·   migliore · 最好: ${scores.max()}%", fontSize = 13.sp, color = Ancient.InkSoft)
}

@Composable
fun StatTile(value: String, label: String, zh: String, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text(value, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Ancient.Ink)
        Text(label, fontSize = 12.sp, color = Ancient.InkSoft)
        Text(zh, fontSize = 11.sp, color = Ancient.InkSoft)
    }
}

@Composable
fun SpacerW(w: Dp) = Spacer(Modifier.width(w))
