package com.cineasy.app

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private const val SESSION_MS = 10 * 60_000L

/** Sessione quotidiana: ripassi SRS + poche novità, al massimo ~10 minuti. */
@Composable
fun SessionScreen(course: Course, voice: ChineseVoice, progress: Progress, back: () -> Unit) {
    val all = remember { course.allEntries() }
    val byHanzi = remember { all.associateBy { it.hanzi } }
    // Se oggi avevi lasciato la sessione a metà, riparte da lì.
    val saved = remember { progress.loadSession() }
    val queue = remember {
        mutableStateListOf<Pair<String, Boolean>>().apply {
            addAll(saved?.second ?: Srs.plan(all.map { it.hanzi }, progress.cards(), progress.today()))
            removeAll { it.first !in byHanzi }
        }
    }
    val retried = remember { mutableSetOf<String>() }
    val newCards = remember { mutableStateListOf<String>() }
    val xpStart = remember { progress.xp }
    var bestCombo by remember { mutableIntStateOf(0) }
    val startedAt = remember { System.currentTimeMillis() }
    var pos by remember { mutableIntStateOf(saved?.first ?: 0) }
    var right by remember { mutableIntStateOf(0) }
    var asked by remember { mutableIntStateOf(0) }
    var over by remember { mutableStateOf(false) }
    val finished = over || pos >= queue.size

    LaunchedEffect(finished) { if (finished) { progress.finishDay(); progress.clearSession() } }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            BiOutlined("Esci", "退出", onClick = back)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Sessione di oggi", fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                Text("今日练习 · ${minOf(pos + 1, queue.size)}/${queue.size}", fontSize = 13.sp, color = Ancient.InkSoft)
            }
        }
        LinearProgressIndicator(
            progress = { if (queue.isEmpty()) 1f else minOf(pos, queue.size).toFloat() / queue.size },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            color = Ancient.Cinnabar, trackColor = Ancient.Mist,
        )
        AnimatedContent(
            targetState = if (finished) -1 else pos,
            transitionSpec = { fadeIn(tween(400)) togetherWith fadeOut(tween(250)) },
            label = "card",
        ) { p ->
            if (p < 0) SessionDone(queue.isEmpty(), right, asked, bestCombo, progress.xp - xpStart, newCards.mapNotNull { byHanzi[it] }, progress, back)
            else {
                val (h, isNew) = queue[p]
                val e = byHanzi.getValue(h)
                SessionCard(e, isNew, all, voice) { correct ->
                    val today = progress.today()
                    val old = progress.cards()[h]
                    when {
                        isNew || old == null -> { progress.put(h, Srs.learn(today)); progress.learnedNew(); newCards.add(h) }
                        else -> {
                            asked++
                            if (correct) right++
                            bestCombo = maxOf(bestCombo, progress.combo)
                            progress.put(h, Srs.review(old, correct, today))
                            progress.record(Skill.ASCOLTO, correct)
                            // Sbagliata: torna una volta in fondo alla sessione.
                            if (!correct && retried.add(h)) queue.add(h to false)
                        }
                    }
                    if (System.currentTimeMillis() - startedAt > SESSION_MS) over = true
                    pos++
                    progress.saveSession(pos, queue)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SessionCard(e: Entry, isNew: Boolean, pool: List<Entry>, voice: ChineseVoice, done: (Boolean) -> Unit) {
    var run by remember(e) { mutableIntStateOf(0) }
    var heard by remember(e) { mutableStateOf(false) }
    var chosen by remember(e) { mutableStateOf<Entry?>(null) }
    var revealed by remember(e) { mutableStateOf(false) }
    val options = remember(e) {
        (pool.filter { it.hanzi != e.hanzi && it.meaning != e.meaning && it.lesson <= e.lesson + 1 }
            .shuffled().take(3) + e).shuffled()
    }
    LaunchedEffect(e, run) { if (e.scene.isEmpty()) { voice.speak(e.hanzi); heard = true } }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (isNew) Text("Nuovo · 新", color = Ancient.Ochre, fontWeight = FontWeight.Bold)
        SoftCard(Modifier.fillMaxWidth()) {
            if (e.scene.isNotEmpty()) ScenePlayer(e, voice, run, reveal = false) { heard = true }
            else Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(e.emoji, fontSize = 72.sp)
                Text("Ascolta… · 听…", fontSize = 17.sp, color = Ancient.InkSoft)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BiOutlined("Riascolta", "再听") { voice.speak(e.hanzi) }
            if (e.scene.isNotEmpty()) BiOutlined("Rivedi", "再看") { run++ }
        }

        if (!revealed) {
            if (isNew) {
                Text("Ascolta bene: è una parola nuova.", color = Ancient.InkSoft, textAlign = TextAlign.Center)
                BiButton("Scopri", "揭晓", enabled = heard, container = Ancient.Jade) { revealed = true }
            } else if (heard) {
                Bi("Che cosa vuol dire?", "什么意思？")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(10.dp), maxItemsInEachRow = 2) {
                    options.forEach { o ->
                        SoftCard(Modifier.width(150.dp).clickable { chosen = o; revealed = true }) {
                            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(o.emoji, fontSize = 30.sp)
                                Text(o.meaning, fontSize = 15.sp, textAlign = TextAlign.Center)
                            }
                        }
                    }
                }
            }
        } else {
            val ok = isNew || chosen == e
            if (!isNew) {
                val col by animateColorAsState(if (ok) Ancient.Jade else Ancient.Cinnabar, tween(400), label = "res")
                Text(if (ok) "Giusto! · 对！" else "Non era “${chosen?.meaning}” · 不对", color = col,
                    fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            }
            SoftCard(Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(e.hanzi, fontSize = 56.sp, color = Ancient.Ink)
                    Text(e.pinyin, fontSize = 22.sp, color = Ancient.Cinnabar)
                    Text(e.meaning, fontSize = 18.sp)
                }
                if (e.logic.isNotEmpty()) {
                    Spacer(Modifier.size(6.dp))
                    Text(e.logic, fontSize = 15.sp, color = Ancient.InkSoft)
                }
                e.example?.let { ExampleLine(it, voice) }
            }
            BiButton("Avanti", "下一个", container = Ancient.Indigo) { done(ok) }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SessionDone(empty: Boolean, right: Int, asked: Int, bestCombo: Int, xp: Int, newCards: List<Entry>,
                        progress: Progress, back: () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically)) {
        Text(if (empty) "🍵" else "🏮", fontSize = 72.sp)
        if (empty) Bi("Niente da ripassare oggi", "今天没有复习")
        else Bi("Sessione completata!", "完成了！")
        if (xp > 0) Text("+$xp XP", fontSize = 30.sp, fontWeight = FontWeight.Bold, color = Ancient.Ochre)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (asked > 0) StatTile("$right/$asked", "ripassi giusti", "对了", Modifier.weight(1f))
            if (bestCombo > 1) StatTile("🔥 $bestCombo", "combo migliore", "连对", Modifier.weight(1f))
            StatTile("${progress.streak()}", "giorni di fila", "连续", Modifier.weight(1f))
        }
        if (newCards.isNotEmpty()) {
            Bi("Nuove carte nell'album!", "新卡片")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                newCards.forEach { CollectCard(it, Rarity.COMMON, Modifier.width(80.dp)) }
            }
        }
        BiButton("Torna alla home", "返回", onClick = back)
    }
}
