package com.cineasy.app

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Sillabe con i quattro toni (coppie minime). I caratteri servono solo alla voce: a schermo c'è il pinyin. */
private val SETS = listOf(
    "ma" to listOf("妈", "麻", "马", "骂"),
    "ba" to listOf("八", "拔", "把", "爸"),
    "shi" to listOf("诗", "十", "使", "是"),
    "yi" to listOf("衣", "姨", "椅", "意"),
    "wu" to listOf("屋", "无", "五", "雾"),
    "tang" to listOf("汤", "糖", "躺", "烫"),
    "guo" to listOf("锅", "国", "果", "过"),
    "tao" to listOf("掏", "桃", "讨", "套"),
)

private val TONE_NAMES = listOf("1° alto e piatto", "2° sale", "3° scende e risale", "4° scende secco")

/** Livelli di Chao (1 basso … 5 alto) per i quattro toni. */
private val CHAO = listOf(listOf(5f, 5f), listOf(3f, 5f), listOf(2f, 1f, 4f), listOf(5f, 1f))

fun markTone(s: String, tone: Int): String {
    val marks = mapOf('a' to "āáǎà", 'e' to "ēéěè", 'i' to "īíǐì", 'o' to "ōóǒò", 'u' to "ūúǔù", 'ü' to "ǖǘǚǜ")
    val i = when {
        'a' in s -> s.indexOf('a')
        'e' in s -> s.indexOf('e')
        "ou" in s -> s.indexOf('o')
        else -> s.indexOfLast { it in marks }
    }
    return s.substring(0, i) + marks.getValue(s[i])[tone - 1] + s.substring(i + 1)
}

/** Disegno della curva del tono; [user] = curva misurata (semitoni) da sovrapporre. */
@Composable
fun ToneGlyph(tone: Int, size: Dp = 56.dp, color: Color = Ancient.Cinnabar, user: FloatArray? = null) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height
        fun y(level: Float) = h - (level - 1f) / 4f * h * 0.8f - h * 0.1f
        for (l in 1..5) drawLine(Ancient.Mist, Offset(0f, y(l.toFloat())), Offset(w, y(l.toFloat())), 1f)
        if (tone in 1..4) {
            val pts = CHAO[tone - 1]
            val path = Path()
            pts.forEachIndexed { i, lv ->
                val x = w * 0.1f + w * 0.8f * i / (pts.size - 1)
                if (i == 0) path.moveTo(x, y(lv)) else path.lineTo(x, y(lv))
            }
            drawPath(path, color, style = Stroke(width = size.toPx() / 14, cap = StrokeCap.Round))
        }
        user?.let { u ->
            val lo = minOf(u.minOrNull() ?: 0f, -3f); val hi = maxOf(u.maxOrNull() ?: 0f, 3f)
            val path = Path()
            u.forEachIndexed { i, st ->
                val x = w * 0.1f + w * 0.8f * i / (u.size - 1)
                val lv = 1f + 4f * (st - lo) / (hi - lo)
                if (i == 0) path.moveTo(x, y(lv)) else path.lineTo(x, y(lv))
            }
            drawPath(path, Ancient.Indigo, style = Stroke(width = size.toPx() / 20, cap = StrokeCap.Round))
        }
    }
}

@Composable
fun ToneScreen(voice: ChineseVoice, progress: Progress, back: () -> Unit) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            BiOutlined("Indietro", "返回", onClick = back)
            Spacer(Modifier.width(12.dp))
            Column {
                Text("Allenamento toni", fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                Text("声调练习", fontSize = 13.sp, color = Ancient.InkSoft)
            }
        }
        TabRow(selectedTabIndex = tab, containerColor = Ancient.Rice, contentColor = Ancient.Cinnabar) {
            listOf("Ascolta i toni" to "听声调", "Di' il tono" to "说声调").forEachIndexed { i, (label, zh) ->
                Tab(selected = tab == i, onClick = { tab = i }, modifier = Modifier.padding(vertical = 6.dp)) {
                    Bi(label, zh, if (tab == i) Ancient.Cinnabar else Ancient.InkSoft)
                }
            }
        }
        AnimatedContent(tab, transitionSpec = { fadeIn(tween(350)) togetherWith fadeOut(tween(250)) }, label = "tones") {
            if (it == 0) ListenTones(voice, progress) else SayTone(voice, progress)
        }
    }
}

private fun randomTarget() = SETS.random() to (1..4).random()

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ListenTones(voice: ChineseVoice, progress: Progress) {
    var q by remember { mutableStateOf(randomTarget()) }
    var chosen by remember(q) { mutableStateOf<Int?>(null) }
    var score by remember { mutableIntStateOf(0) }
    var total by remember { mutableIntStateOf(0) }
    val (set, tone) = q
    LaunchedEffect(q, voice.state) { voice.speak(set.second[tone - 1]) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Punti · 分数  $score / $total", color = Ancient.InkSoft)
        Bi("Quale tono hai sentito?", "你听到第几声？")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BiButton("Ascolta di nuovo", "再听") { voice.speak(set.second[tone - 1]) }
            BiOutlined("Lento", "慢") { voice.speak(set.second[tone - 1], slow = true) }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(10.dp), maxItemsInEachRow = 2) {
            (1..4).forEach { t ->
                val bg = when {
                    chosen == null -> Ancient.Paper
                    t == tone -> Ancient.Jade.copy(alpha = 0.35f)
                    t == chosen -> Ancient.Cinnabar.copy(alpha = 0.3f)
                    else -> Ancient.Paper
                }
                SoftCard(Modifier.width(150.dp).clickable(enabled = chosen == null) {
                    chosen = t; total++; if (t == tone) score++
                    progress.record(Skill.ASCOLTO, t == tone)
                }, color = bg) {
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(markTone(set.first, t), fontSize = 30.sp, color = Ancient.Ink)
                        ToneGlyph(t, 44.dp)
                        Text(TONE_NAMES[t - 1], fontSize = 12.sp, color = Ancient.InkSoft, textAlign = TextAlign.Center)
                    }
                }
            }
        }
        chosen?.let { c ->
            Text(if (c == tone) "Giusto! · 对！" else "Era il ${tone}° tono · 是第${tone}声", fontSize = 18.sp,
                color = if (c == tone) Ancient.Jade else Ancient.Cinnabar, fontWeight = FontWeight.SemiBold)
            Text("Confronta · 比较", color = Ancient.InkSoft)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(6.dp)) {
                (1..4).forEach { t -> BiOutlined(markTone(set.first, t), "${t}声") { voice.speak(set.second[t - 1]) } }
            }
            BiButton("Avanti", "下一个", container = Ancient.Indigo) { q = randomTarget() }
        }
    }
}

@SuppressLint("MissingPermission")
private suspend fun record(ms: Int = 1600, sr: Int = 16000): ShortArray = withContext(Dispatchers.IO) {
    val min = AudioRecord.getMinBufferSize(sr, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
    val rec = AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION, sr, AudioFormat.CHANNEL_IN_MONO,
        AudioFormat.ENCODING_PCM_16BIT, maxOf(min, sr))
    if (rec.state != AudioRecord.STATE_INITIALIZED) { rec.release(); return@withContext ShortArray(0) }
    val out = ShortArray(sr * ms / 1000)
    var off = 0
    try {
        rec.startRecording()
        while (off < out.size) {
            val n = rec.read(out, off, minOf(1024, out.size - off))
            if (n <= 0) break
            off += n
        }
    } finally { rec.stop(); rec.release() }
    out
}

@Composable
private fun SayTone(voice: ChineseVoice, progress: Progress) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var q by remember { mutableStateOf(randomTarget()) }
    var busy by remember { mutableStateOf(false) }
    var shape by remember(q) { mutableStateOf<FloatArray?>(null) }
    var got by remember(q) { mutableStateOf<Int?>(null) }
    var denied by remember { mutableStateOf(false) }
    val (set, tone) = q

    fun go() {
        busy = true
        scope.launch {
            val pcm = record()
            val s = withContext(Dispatchers.Default) { Pitch.shape(Pitch.contour(pcm)) }
            val g = Pitch.classify(s)
            shape = s; got = g; busy = false
            if (g != Pitch.NONE) progress.record(Skill.PARLATO, g == q.second)
        }
    }
    val perm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        denied = !ok; if (ok) go()
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Bi("Di' questa sillaba con il tono giusto", "用正确的声调说")
        SoftCard {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(markTone(set.first, tone), fontSize = 52.sp, color = Ancient.Ink)
                ToneGlyph(tone, 96.dp, user = shape)
                Text(TONE_NAMES[tone - 1], color = Ancient.InkSoft)
                if (shape != null) Text("rosso = modello · blu = la tua voce", fontSize = 12.sp, color = Ancient.InkSoft)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BiOutlined("Ascolta", "听") { voice.speak(set.second[tone - 1]) }
            BiButton(if (busy) "Parla ora…" else "Registra", if (busy) "请说…" else "录音",
                enabled = !busy, container = Ancient.Cinnabar) {
                if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) go()
                else perm.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
        if (denied) Text("Serve il permesso del microfono · 需要麦克风权限", color = Ancient.Cinnabar)
        got?.let { g ->
            val (txt, col) = when (g) {
                tone -> "Perfetto, ${tone}° tono! · 很好！" to Ancient.Jade
                Pitch.NONE -> "Non ho sentito bene: più vicino e più lungo · 再说一次" to Ancient.Ochre
                else -> "Sembrava il ${g}° tono · 像第${g}声" to Ancient.Cinnabar
            }
            Text(txt, fontSize = 18.sp, color = col, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
            BiButton("Avanti", "下一个", container = Ancient.Indigo) { q = randomTarget() }
        }
        Text("L'analisi è approssimativa: parla con calma, una sillaba sola, in un posto silenzioso.",
            fontSize = 12.sp, color = Ancient.InkSoft, textAlign = TextAlign.Center)
    }
}
