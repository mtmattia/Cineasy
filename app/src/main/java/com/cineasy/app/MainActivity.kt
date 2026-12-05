package com.cineasy.app

import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Bundle
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { CineasyTheme { App() } }
    }
}

@Composable
fun App() {
    val ctx = LocalContext.current
    val course = remember { CourseRepo.load(ctx) }
    val voice = remember { ChineseVoice(ctx) }
    val progress = remember { Progress(ctx) }
    val updater = remember { Updater(ctx, progress) }
    LaunchedEffect(Unit) { updater.autoCheck() }
    DisposableEffect(Unit) { onDispose { voice.shutdown() } }
    // Schermate: "home", "lesson:N", "session", "tones", "games", "test", "album"
    var route by rememberSaveable { mutableStateOf("home") }
    BackHandler(enabled = route != "home") { route = "home" }
    // Ricorda dove eri: la home propone "Riprendi".
    LaunchedEffect(route) {
        progress.resetCombo()
        if (route != "home" && route != "test" && route != "album") progress.lastRoute = route
    }

    Surface(Modifier.fillMaxSize(), color = Ancient.Rice) {
        Box(Modifier.safeDrawingPadding()) {
            AnimatedContent(
                targetState = route,
                transitionSpec = { fadeIn(tween(450)) togetherWith fadeOut(tween(300)) },
                label = "screen",
            ) { r ->
                val home = { route = "home" }
                val lesson = course.lezioni.firstOrNull { "lesson:${it.n}" == r }
                when {
                    lesson != null -> LessonScreen(lesson, course, voice, progress, home)
                    r == "session" -> SessionScreen(course, voice, progress, home)
                    r == "tones" -> ToneScreen(voice, progress, home)
                    r == "games" -> GamesScreen(course, voice, progress, home)
                    r == "test" -> TestScreen(course, voice, progress, home)
                    r == "album" -> AlbumScreen(course, voice, progress, home)
                    else -> Home(course, voice, progress, updater) { route = it }
                }
            }
            RewardOverlay(progress)
        }
    }
}

private val TAB_NAMES = listOf("Caratteri", "Parole", "Ascolto", "Parlato")

private fun routeLabel(r: String, course: Course, progress: Progress): Pair<String, String>? = when {
    r.startsWith("lesson:") -> r.removePrefix("lesson:").toIntOrNull()?.let { n ->
        course.lezioni.firstOrNull { it.n == n }?.let { l -> "Lezione $n · ${l.titolo} · ${TAB_NAMES[progress.tab(n).coerceIn(0, 3)]}" to "第${n}课" }
    }
    r == "session" -> if (progress.loadSession() != null) "Sessione di oggi, lasciata a metà" to "今日练习" else null
    r == "tones" -> "Allenamento toni" to "声调练习"
    r == "games" -> "Giochi di memoria" to "记忆游戏"
    else -> null
}

@Composable
fun Home(course: Course, voice: ChineseVoice, progress: Progress, updater: Updater, go: (String) -> Unit) {
    val ctx = LocalContext.current
    val ver = progress.version
    val today = progress.today()
    val all = remember { course.allEntries() }
    val cards = remember(ver) { progress.cards() }
    val stats = remember(ver) { progress.stats() }
    val due = cards.count { it.value.due <= today }
    val level = Stats.level(cards.values.map { it.box }, all.size)
    val gamesDone = remember(ver) { progress.gamesDone() }
    var showStats by rememberSaveable { mutableStateOf(false) }
    val resume = remember(ver) { progress.lastRoute?.let { r -> routeLabel(r, course, progress)?.let { r to it } } }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("汉字积木", fontSize = 30.sp, color = Ancient.Cinnabar, fontWeight = FontWeight.Bold)
                    Text("Cinese a mattoni", fontSize = 16.sp, color = Ancient.Ink)
                }
                Text(
                    if (progress.sounds) "🔊" else "🔇", fontSize = 26.sp,
                    modifier = Modifier.clickable { progress.sounds = !progress.sounds }.padding(8.dp),
                )
            }
        }
        item { PlayCard(progress, due, newLeft = all.count { it.hanzi !in cards }, go = go) }
        item { QuestCard(remember(ver) { progress.quests() }, remember(ver) { progress.counters() }) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ModeTile("🎴", "Album", "图鉴", "${cards.size}/${all.size}", Ancient.Indigo, Modifier.weight(1f)) { go("album") }
                ModeTile("🎲", "Giochi", "游戏", "${gamesDone.size}/3 oggi", Ancient.Ochre, Modifier.weight(1f)) { go("games") }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ModeTile("🎵", "Toni", "声调", "orecchio e voce", Ancient.Jade, Modifier.weight(1f)) { go("tones") }
                ModeTile("🎯", "Test", "测验", "10 domande", Ancient.Cinnabar, Modifier.weight(1f)) { go("test") }
            }
        }
        item { UpdateCard(updater, progress) }
        resume?.let { (r, label) ->
            item {
                SoftCard(Modifier.fillMaxWidth().clickable { go(r) }, color = Ancient.Mist) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("🔖", fontSize = 30.sp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Riprendi · 继续", fontSize = 13.sp, color = Ancient.InkSoft)
                            Text(label.first, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                            Text(label.second, fontSize = 13.sp, color = Ancient.InkSoft)
                        }
                        Text("›", fontSize = 30.sp, color = Ancient.Cinnabar)
                    }
                }
            }
        }
        // ---- Progressi (statistiche dettagliate, a scomparsa) ----
        item {
            SoftCard(Modifier.fillMaxWidth().clickable { showStats = !showStats }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Statistiche · 统计", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Ancient.Cinnabar,
                        modifier = Modifier.weight(1f))
                    Text(if (showStats) "▲" else "▼", color = Ancient.InkSoft)
                }
                if (showStats) {
                Spacer(Modifier.size(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ProgressRing(cards.size, all.size)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Padronanza · 掌握", fontSize = 12.sp, color = Ancient.InkSoft)
                        Text("${level.first} · ${level.second}", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        Text("voci imparate su tutto il corso", fontSize = 12.sp, color = Ancient.InkSoft)
                    }
                }
                Spacer(Modifier.size(10.dp))
                Row(Modifier.fillMaxWidth()) {
                    StatTile("🔥 ${progress.streak()}", "giorni di fila", "连续天数", Modifier.weight(1f))
                    StatTile("${progress.best()}", "record serie", "最长", Modifier.weight(1f))
                    StatTile("$due", "da ripassare", "要复习", Modifier.weight(1f))
                }
                Spacer(Modifier.size(14.dp))
                val ascolto = Stats.accuracy(stats, setOf(Skill.ASCOLTO), today)
                val parlato = Stats.accuracy(stats, setOf(Skill.PARLATO), today)
                fun pct(v: Float?) = v?.let { "${(it * 100).toInt()}%" } ?: "—"
                Text("Precisione ultimi 30 giorni · 准确率", fontSize = 13.sp, color = Ancient.InkSoft)
                Spacer(Modifier.size(6.dp))
                Gauge("Scritto", "书写", Stats.accuracy(stats, setOf(Skill.SCRITTO), today), Ancient.ChartScritto,
                    "leggere i caratteri, pinyin, mattoni")
                Spacer(Modifier.size(8.dp))
                Gauge("Orale", "口语", Stats.accuracy(stats, setOf(Skill.ASCOLTO, Skill.PARLATO), today), Ancient.ChartOrale,
                    "ascolto ${pct(ascolto)} · parlato ${pct(parlato)}")
                Spacer(Modifier.size(14.dp))
                Text("Risposte negli ultimi 14 giorni · 每天的练习", fontSize = 13.sp, color = Ancient.InkSoft)
                DailyBars(Stats.lastDays(stats, today, 14), today)
                Spacer(Modifier.size(12.dp))
                Text("Punteggi dei test · 测验成绩", fontSize = 13.sp, color = Ancient.InkSoft)
                TestLine(remember(ver) { progress.tests() })
                }
            }
        }
        if (voice.state == ChineseVoice.State.MISSING) item {
            SoftCard(color = Ancient.Mist) {
                Text("Manca la voce cinese sul telefono: ascolto e scene saranno muti.", color = Ancient.Ink)
                Text("手机没有中文语音", color = Ancient.InkSoft, fontSize = 13.sp)
                Spacer(Modifier.size(8.dp))
                BiButton("Installa la voce", "安装语音", container = Ancient.Indigo) {
                    try { ctx.startActivity(Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA)) }
                    catch (_: ActivityNotFoundException) {
                        runCatching { ctx.startActivity(Intent("com.android.settings.TTS_SETTINGS")) }
                    }
                }
            }
        }
        item { Text("Lezioni · 课程", fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp)) }
        items(course.lezioni, key = { it.n }) { l ->
            val learnedHere = l.entries().count { it.hanzi in cards }
            val totalHere = l.entries().size
            SoftCard(Modifier.fillMaxWidth().clickable { go("lesson:${l.n}") }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(52.dp).background(if (learnedHere == totalHere) Ancient.Jade else Ancient.Cinnabar, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) { Text("${l.n}", color = Ancient.Paper, fontSize = 22.sp, fontWeight = FontWeight.Bold) }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Lezione ${l.n} · ${l.titolo}", fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                        Text("第${l.n}课 · imparate $learnedHere/$totalHere", fontSize = 13.sp, color = Ancient.InkSoft)
                        Text(l.caratteri.joinToString(" ") { it.hanzi }, fontSize = 22.sp, color = Ancient.Indigo)
                    }
                }
            }
        }
    }
}
