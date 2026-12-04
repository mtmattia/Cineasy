package com.cineasy.app

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.text.Normalizer

data class Game(val id: String, val name: String, val zh: String, val emoji: String, val desc: String)

val GAMES = listOf(
    Game("coppie", "Coppie", "配对", "🃏", "Gira le carte e abbina carattere e significato."),
    Game("mattoni", "Mattoni", "积木", "🧱", "Ricostruisci il carattere dai suoi pezzi."),
    Game("lampo", "Ascolto lampo", "闪听", "⚡", "30 secondi: senti e tocca il carattere giusto."),
    Game("pinyin", "Scrivi il pinyin", "写拼音", "✍️", "Vedi il carattere e scrivi come si legge."),
)

/** Tre giochi al giorno, a rotazione. */
fun gamesOfDay(day: Long): List<Game> = (0 until 3).map { GAMES[((day + it) % GAMES.size).toInt()] }

@Composable
fun GamesScreen(course: Course, voice: ChineseVoice, progress: Progress, back: () -> Unit) {
    var playing by rememberSaveable { mutableStateOf<String?>(null) }
    val learned = remember(progress.version) { progress.cards().keys }
    val pool = remember(learned) { course.practicePool(learned) }
    val today = progress.today()
    val done = remember(progress.version) { progress.gamesDone() }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            BiOutlined(if (playing == null) "Indietro" else "Giochi", if (playing == null) "返回" else "游戏") {
                if (playing == null) back() else playing = null
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text("Giochi di memoria", fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                Text("记忆游戏", fontSize = 13.sp, color = Ancient.InkSoft)
            }
        }
        AnimatedContent(playing, transitionSpec = { fadeIn(tween(400)) togetherWith fadeOut(tween(250)) }, label = "game") { g ->
            val finish: () -> Unit = { g?.let { progress.gameDone(it) }; playing = null }
            when (g) {
                "coppie" -> PairsGame(pool, voice, progress, finish)
                "mattoni" -> BricksGame(course, learned, progress, finish)
                "lampo" -> FlashGame(pool, voice, progress, finish)
                "pinyin" -> PinyinGame(pool, voice, progress, finish)
                else -> LazyColumn(contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    item { Bi("Di oggi · 今日", "每天三个，每天不同") }
                    items(gamesOfDay(today), key = { "d" + it.id }) { GameCard(it, it.id in done) { playing = it.id } }
                    item { Spacer(Modifier.height(8.dp)); Bi("Tutti i giochi", "所有游戏") }
                    items(GAMES, key = { "a" + it.id }) { GameCard(it, false) { playing = it.id } }
                }
            }
        }
    }
}

@Composable
fun GameCard(g: Game, done: Boolean, onClick: () -> Unit) {
    SoftCard(Modifier.fillMaxWidth().clickable(onClick = onClick), color = if (done) Ancient.Mist else Ancient.Paper) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(g.emoji, fontSize = 34.sp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text("${g.name} · ${g.zh}", fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                Text(g.desc, fontSize = 14.sp, color = Ancient.InkSoft)
            }
            if (done) Text("✔", fontSize = 22.sp, color = Ancient.Jade)
        }
    }
}

@Composable
private fun GameOver(emoji: String, title: String, zh: String, detail: String, finish: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically)) {
        Text(emoji, fontSize = 64.sp)
        Bi(title, zh)
        Text(detail, fontSize = 17.sp, textAlign = TextAlign.Center)
        BiButton("Fatto", "完成", container = Ancient.Jade, onClick = finish)
    }
}

// ---------- Coppie: memory con carte coperte ----------
private data class Tile(val key: String, val face: String, val sub: String, val isHanzi: Boolean)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PairsGame(pool: List<Entry>, voice: ChineseVoice, progress: Progress, finish: () -> Unit) {
    val picks = remember { pool.filter { it.hanzi.length <= 2 }.distinctBy { it.meaning }.shuffled().take(4) }
    val tiles = remember {
        picks.flatMap { listOf(Tile(it.hanzi, it.hanzi, "", true), Tile(it.hanzi, it.emoji, it.meaning, false)) }.shuffled()
    }
    val open = remember { mutableStateListOf<Int>() }
    val matched = remember { mutableStateListOf<Int>() }
    var moves by remember { mutableIntStateOf(0) }
    LaunchedEffect(open.size) {
        if (open.size == 2) {
            moves++
            val (a, b) = open[0] to open[1]
            if (tiles[a].key == tiles[b].key) { matched.addAll(listOf(a, b)); voice.speak(tiles[a].key) }
            else delay(900)
            open.clear()
        }
    }
    if (matched.size == tiles.size) {
        LaunchedEffect(Unit) { progress.record(Skill.SCRITTO, moves <= picks.size + 3) }
        GameOver("🃏", "Tutte le coppie!", "全部配对", "Mosse · 步数: $moves (minimo ${picks.size})", finish)
        return
    }
    Column(Modifier.fillMaxSize().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Mosse · 步数: $moves", color = Ancient.InkSoft)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(8.dp), maxItemsInEachRow = 4) {
            tiles.forEachIndexed { i, t ->
                val up = i in open || i in matched
                val bg by animateColorAsState(
                    when { i in matched -> Ancient.Jade.copy(alpha = 0.3f); up -> Ancient.Paper; else -> Ancient.Cinnabar },
                    tween(300), label = "tile")
                SoftCard(Modifier.width(78.dp).height(96.dp).clickable(enabled = !up && open.size < 2) { open.add(i) }, color = bg) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        if (!up) Text("砖", fontSize = 26.sp, color = Ancient.Paper)
                        else Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(t.face, fontSize = if (t.isHanzi) 28.sp else 24.sp)
                            if (t.sub.isNotEmpty()) Text(t.sub, fontSize = 10.sp, textAlign = TextAlign.Center, maxLines = 2)
                        }
                    }
                }
            }
        }
    }
}

// ---------- Mattoni: ricomporre il carattere dai componenti ----------
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BricksGame(course: Course, learned: Set<String>, progress: Progress, finish: () -> Unit) {
    val upTo = remember { course.reachedLesson(learned) }
    val chars = remember { course.lezioni.filter { it.n <= upTo }.flatMap { it.caratteri } }
    val rounds = remember { chars.filter { it.componenti.size >= 2 }.shuffled().take(5) }
    val bricks = remember { (chars.flatMap { it.componenti } + chars.filter { it.componenti.isEmpty() }.map { it.hanzi }).distinct() }
    var round by remember { mutableIntStateOf(0) }
    var score by remember { mutableIntStateOf(0) }
    if (rounds.isEmpty()) { GameOver("🧱", "Serve qualche lezione in più", "再学一点", "Questo gioco si sblocca dalla lezione 1.", finish); return }
    if (round >= rounds.size) {
        GameOver("🧱", "Mattoni completati", "完成", "Giusti · 对了: $score / ${rounds.size}", finish); return
    }
    val c = rounds[round]
    val tiles = remember(c) { (c.componenti.distinct() + bricks.filter { it !in c.componenti && it != c.hanzi }.shuffled().take(4)).shuffled() }
    val chosen = remember(c) { mutableStateListOf<String>() }
    var checked by remember(c) { mutableStateOf<Boolean?>(null) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("${round + 1} / ${rounds.size}", color = Ancient.InkSoft)
        SoftCard(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(c.icona, fontSize = 52.sp)
                Text(c.significato, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                Text("Con quali mattoni si costruisce? · 用什么积木？", fontSize = 14.sp, color = Ancient.InkSoft)
            }
        }
        Text(if (chosen.isEmpty()) "…" else chosen.joinToString(" + "), fontSize = 34.sp, color = Ancient.Indigo)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            tiles.forEach { t ->
                SoftCard(Modifier.width(64.dp).clickable(enabled = checked == null && chosen.size < 3) { chosen.add(t) }) {
                    Text(t, fontSize = 28.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                }
            }
        }
        if (checked == null) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BiOutlined("Cancella", "清除") { chosen.clear() }
            BiButton("Verifica", "检查", enabled = chosen.isNotEmpty()) {
                val ok = chosen.sorted() == c.componenti.sorted()
                checked = ok; if (ok) score++
                progress.record(Skill.SCRITTO, ok)
            }
        } else {
            Text(if (checked == true) "Giusto! · 对！" else "Era · 是: ${c.componenti.joinToString(" + ")}",
                color = if (checked == true) Ancient.Jade else Ancient.Cinnabar, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            Text("${c.componenti.joinToString(" + ")} = ${c.hanzi}  ${c.pinyin}", fontSize = 26.sp)
            Text(c.logica, fontSize = 14.sp, color = Ancient.InkSoft, textAlign = TextAlign.Center)
            BiButton("Avanti", "下一个", container = Ancient.Indigo) { round++ }
        }
    }
}

// ---------- Ascolto lampo: 30 secondi ----------
@Composable
private fun FlashGame(pool: List<Entry>, voice: ChineseVoice, progress: Progress, finish: () -> Unit) {
    var left by remember { mutableIntStateOf(30) }
    var score by remember { mutableIntStateOf(0) }
    var n by remember { mutableIntStateOf(0) }
    val target = remember(n) { pool.random() }
    val options = remember(n) { (pool.filter { it.hanzi != target.hanzi }.shuffled().take(2) + target).shuffled() }
    var wrong by remember(n) { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) { while (left > 0) { delay(1000); left-- } }
    LaunchedEffect(n) { voice.speak(target.hanzi) }
    if (left <= 0) {
        LaunchedEffect(Unit) { progress.setBest("lampo", score) }
        GameOver("⚡", "Tempo!", "时间到", "Giusti in 30 secondi · 对了: $score\nRecord · 最高: ${maxOf(score, progress.best("lampo"))}", finish)
        return
    }
    Column(Modifier.fillMaxSize().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)) {
        LinearProgressIndicator(progress = { left / 30f }, modifier = Modifier.fillMaxWidth(),
            color = Ancient.Ochre, trackColor = Ancient.Mist)
        Text("⏱ $left s   ·   Punti · 分数 $score", color = Ancient.InkSoft)
        BiOutlined("Riascolta", "再听") { voice.speak(target.hanzi) }
        options.forEach { o ->
            val bg by animateColorAsState(if (o.hanzi == wrong) Ancient.Cinnabar.copy(alpha = 0.3f) else Ancient.Paper, tween(200), label = "f")
            SoftCard(Modifier.fillMaxWidth().clickable {
                val ok = o.hanzi == target.hanzi
                progress.record(Skill.ASCOLTO, ok)
                if (ok) { score++; n++ } else { wrong = o.hanzi }
            }, color = bg) {
                Text(o.hanzi, fontSize = 36.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
            }
        }
        if (wrong != null) BiButton("Salta", "跳过", container = Ancient.Indigo) { n++ }
    }
}

// ---------- Scrivi il pinyin: recupero attivo ----------
fun pinyinKey(s: String): String = Normalizer.normalize(s.lowercase().replace("ü", "v"), Normalizer.Form.NFD)
    .filter { it in 'a'..'z' }

@Composable
private fun PinyinGame(pool: List<Entry>, voice: ChineseVoice, progress: Progress, finish: () -> Unit) {
    val rounds = remember { pool.filter { it.hanzi.length <= 3 }.shuffled().take(6) }
    var i by remember { mutableIntStateOf(0) }
    var score by remember { mutableIntStateOf(0) }
    if (i >= rounds.size) { GameOver("✍️", "Fatto!", "完成", "Giusti · 对了: $score / ${rounds.size}", finish); return }
    val e = rounds[i]
    var text by remember(e) { mutableStateOf("") }
    var result by remember(e) { mutableStateOf<Boolean?>(null) }
    val check = {
        val ok = pinyinKey(text) == pinyinKey(e.pinyin)
        result = ok; if (ok) score++
        progress.record(Skill.SCRITTO, ok)
        voice.speak(e.hanzi)
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("${i + 1} / ${rounds.size}", color = Ancient.InkSoft)
        Text(e.hanzi, fontSize = 72.sp)
        Text("Come si legge? I toni sono facoltativi (es. ni hao). · 怎么读？", fontSize = 14.sp,
            color = Ancient.InkSoft, textAlign = TextAlign.Center)
        OutlinedTextField(
            value = text, onValueChange = { if (result == null) text = it }, singleLine = true,
            label = { Text("pinyin") }, shape = androidx.compose.material3.MaterialTheme.shapes.medium,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii, imeAction = ImeAction.Done, autoCorrectEnabled = false),
            keyboardActions = KeyboardActions(onDone = { if (result == null && text.isNotBlank()) check() }),
        )
        if (result == null) BiButton("Verifica", "检查", enabled = text.isNotBlank()) { check() }
        else {
            Text(if (result == true) "Giusto! · 对！" else "Si legge · 读: ${e.pinyin}",
                color = if (result == true) Ancient.Jade else Ancient.Cinnabar, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            Text("${e.pinyin} · ${e.meaning}", fontSize = 18.sp)
            BiButton("Avanti", "下一个", container = Ancient.Indigo) { i++ }
        }
    }
}
