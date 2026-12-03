package com.cineasy.app

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.delay

private val tabs = listOf("Caratteri" to "汉字", "Parole" to "词语", "Ascolto" to "听力", "Parlato" to "口语")

@Composable
fun LessonScreen(lesson: Lesson, course: Course, voice: ChineseVoice, back: () -> Unit) {
    var tab by rememberSaveable(lesson.n) { mutableIntStateOf(0) }
    var scene by remember { mutableStateOf<Entry?>(null) }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            BiOutlined("Lezioni", "课程", onClick = back)
            Spacer(Modifier.width(12.dp))
            Column {
                Text("Lezione ${lesson.n} · ${lesson.titolo}", fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                Text("第${lesson.n}课", fontSize = 13.sp, color = Ancient.InkSoft)
            }
        }
        TabRow(selectedTabIndex = tab, containerColor = Ancient.Rice, contentColor = Ancient.Cinnabar) {
            tabs.forEachIndexed { i, (label, zh) ->
                Tab(selected = tab == i, onClick = { tab = i }, modifier = Modifier.padding(vertical = 6.dp)) {
                    Bi(label, zh, if (tab == i) Ancient.Cinnabar else Ancient.InkSoft)
                }
            }
        }
        AnimatedContent(
            targetState = tab,
            transitionSpec = {
                val dir = if (targetState > initialState) 1 else -1
                (slideInHorizontally(tween(350)) { it * dir / 4 } + fadeIn(tween(350))) togetherWith
                    (slideOutHorizontally(tween(250)) { -it * dir / 4 } + fadeOut(tween(250)))
            },
            label = "tab",
        ) { t ->
            when (t) {
                0 -> CharsTab(lesson, voice)
                1 -> WordsTab(lesson, voice) { scene = it }
                2 -> ListenTab(lesson, course, voice)
                else -> SpeakTab(lesson, voice)
            }
        }
    }
    scene?.let { SceneDialog(it, voice) { scene = null } }
}

@Composable
private fun CharsTab(lesson: Lesson, voice: ChineseVoice) {
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        items(lesson.caratteri, key = { it.hanzi }) { c ->
            SoftCard(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(c.hanzi, fontSize = 64.sp, color = Ancient.Ink)
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f)) {
                        Text(c.pinyin, fontSize = 22.sp, color = Ancient.Cinnabar, fontWeight = FontWeight.SemiBold)
                        Text(c.significato, fontSize = 17.sp)
                        if (c.componenti.isNotEmpty())
                            Text(c.componenti.joinToString(" + "), fontSize = 18.sp, color = Ancient.Indigo)
                    }
                    Text(c.icona, fontSize = 36.sp)
                }
                Spacer(Modifier.size(6.dp))
                Text(c.logica, fontSize = 15.sp, color = Ancient.InkSoft)
                Spacer(Modifier.size(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BiButton("Ascolta", "听") { voice.speak(c.hanzi) }
                    BiOutlined("Lento", "慢") { voice.speak(c.hanzi, slow = true) }
                }
            }
        }
    }
}

@Composable
private fun WordsTab(lesson: Lesson, voice: ChineseVoice, showScene: (Entry) -> Unit) {
    val items = lesson.sceneEntries()
    if (items.isEmpty()) {
        Text("Questa lezione ha solo caratteri: allenati con Ascolto. · 本课只有汉字",
            Modifier.padding(24.dp), color = Ancient.InkSoft)
        return
    }
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        items(items, key = { it.hanzi }) { e ->
            SoftCard(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(e.hanzi, fontSize = 34.sp)
                        Text(e.pinyin, fontSize = 18.sp, color = Ancient.Cinnabar)
                        Text(e.meaning, fontSize = 16.sp)
                    }
                    Text(e.emoji, fontSize = 34.sp)
                }
                Spacer(Modifier.size(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BiButton("Guarda la scena", "看场景", container = Ancient.Jade) { showScene(e) }
                    BiOutlined("Ascolta", "听") { voice.speak(e.hanzi) }
                }
            }
        }
    }
}

/** Mini-storia: i quadri scorrono da soli, alla fine si sente la battuta in cinese. */
@Composable
fun SceneDialog(e: Entry, voice: ChineseVoice, close: () -> Unit) {
    var run by remember { mutableIntStateOf(0) }
    var step by remember { mutableIntStateOf(0) }
    LaunchedEffect(e, run) {
        step = 0
        while (step < e.scene.size) { delay(2200); step++ }
        voice.speak(e.hanzi)
    }
    Dialog(onDismissRequest = close, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        SoftCard(Modifier.fillMaxWidth().padding(20.dp)) {
            AnimatedContent(
                targetState = step,
                transitionSpec = { (fadeIn(tween(500)) + scaleIn(tween(500), 0.9f)) togetherWith fadeOut(tween(300)) },
                label = "scene",
            ) { s ->
                Column(Modifier.fillMaxWidth().heightIn(min = 220.dp), horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center) {
                    if (s < e.scene.size) {
                        Text(e.scene[s].emoji, fontSize = 72.sp)
                        Spacer(Modifier.size(12.dp))
                        Text(e.scene[s].testo, fontSize = 19.sp, textAlign = TextAlign.Center)
                    } else {
                        Text(e.emoji, fontSize = 44.sp)
                        Text(e.hanzi, fontSize = 52.sp, color = Ancient.Cinnabar)
                        Text(e.pinyin, fontSize = 22.sp)
                        Text(e.meaning, fontSize = 17.sp, color = Ancient.InkSoft)
                    }
                }
            }
            Spacer(Modifier.size(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
                BiButton("Rivedi", "再看", container = Ancient.Jade) { run++ }
                BiButton("Ascolta", "听") { voice.speak(e.hanzi) }
                BiOutlined("Chiudi", "关闭", onClick = close)
            }
        }
    }
}

private data class Question(val target: Entry, val options: List<Entry>)

private fun newQuestion(lesson: Lesson, course: Course): Question {
    val target = lesson.entries().random()
    val pool = course.lezioni.filter { it.n <= lesson.n }.flatMap { it.entries() }
        .distinctBy { it.hanzi }
        .filter { it.hanzi != target.hanzi && it.meaning != target.meaning }
    return Question(target, (pool.shuffled().take(3) + target).shuffled())
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ListenTab(lesson: Lesson, course: Course, voice: ChineseVoice) {
    var q by remember(lesson.n) { mutableStateOf(newQuestion(lesson, course)) }
    var chosen by remember(q) { mutableStateOf<Entry?>(null) }
    var score by remember(lesson.n) { mutableIntStateOf(0) }
    var total by remember(lesson.n) { mutableIntStateOf(0) }
    LaunchedEffect(q, voice.state) { voice.speak(q.target.hanzi) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Punti · 分数  $score / $total", color = Ancient.InkSoft)
        Bi("Cosa hai sentito?", "你听到了什么？", Ancient.Ink)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BiButton("Ascolta di nuovo", "再听") { voice.speak(q.target.hanzi) }
            BiOutlined("Lento", "慢") { voice.speak(q.target.hanzi, slow = true) }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(10.dp), maxItemsInEachRow = 2) {
            q.options.forEach { o ->
                val target = when {
                    chosen == null -> Ancient.Paper
                    o == q.target -> Ancient.Jade.copy(alpha = 0.35f)
                    o == chosen -> Ancient.Cinnabar.copy(alpha = 0.3f)
                    else -> Ancient.Paper
                }
                val bg by animateColorAsState(target, tween(400), label = "opt")
                SoftCard(Modifier.width(150.dp).clickable(enabled = chosen == null) {
                    chosen = o; total++; if (o == q.target) score++
                }, color = bg) {
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(o.emoji, fontSize = 34.sp)
                        Text(o.meaning, fontSize = 15.sp, textAlign = TextAlign.Center)
                    }
                }
            }
        }
        chosen?.let { c ->
            Text(if (c == q.target) "Giusto! · 对！" else "Era questo · 是这个", fontSize = 18.sp,
                color = if (c == q.target) Ancient.Jade else Ancient.Cinnabar, fontWeight = FontWeight.SemiBold)
            Text(q.target.hanzi, fontSize = 44.sp)
            Text(q.target.pinyin, fontSize = 20.sp, color = Ancient.Cinnabar)
            BiButton("Avanti", "下一个", container = Ancient.Indigo) { q = newQuestion(lesson, course) }
        }
    }
}

@Composable
private fun SpeakTab(lesson: Lesson, voice: ChineseVoice) {
    val targets = remember(lesson.n) { lesson.sceneEntries().ifEmpty { lesson.entries() }.shuffled() }
    var idx by remember(lesson.n) { mutableIntStateOf(0) }
    val e = targets[idx % targets.size]
    var hint by remember(e) { mutableStateOf(false) }
    var heard by remember(e) { mutableStateOf<List<String>?>(null) }
    var error by remember(e) { mutableStateOf<String?>(null) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        if (r.resultCode == Activity.RESULT_OK)
            heard = r.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS).orEmpty()
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SoftCard(Modifier.fillMaxWidth()) {
            if (e.scene.isNotEmpty()) e.scene.forEach { f ->
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 4.dp)) {
                    Text(f.emoji, fontSize = 36.sp)
                    Spacer(Modifier.width(12.dp))
                    Text(f.testo, fontSize = 17.sp)
                }
            } else Text(e.emoji, fontSize = 48.sp)
            Text("“${e.meaning}”", fontSize = 18.sp, color = Ancient.Indigo, fontWeight = FontWeight.SemiBold)
        }
        Bi("Come si dice in cinese?", "中文怎么说？", Ancient.Ink)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BiButton("Parla", "说", container = Ancient.Cinnabar) {
                val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                    .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "zh-CN")
                    .putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
                    .putExtra(RecognizerIntent.EXTRA_PROMPT, e.meaning)
                try { launcher.launch(i); error = null }
                catch (_: ActivityNotFoundException) { error = "Riconoscimento vocale non disponibile · 没有语音识别" }
            }
            BiOutlined("Aiuto", "提示") { hint = true }
        }
        if (hint) Text(e.pinyin, fontSize = 22.sp, color = Ancient.Cinnabar)
        error?.let { Text(it, color = Ancient.Cinnabar) }
        heard?.let { h ->
            val res = Match.check(h, e.hanzi)
            val (txt, col) = when (res) {
                Match.Result.OK -> "Perfetto! · 很好！" to Ancient.Jade
                Match.Result.QUASI -> "Quasi! · 差不多" to Ancient.Ochre
                Match.Result.NO -> "Riprova · 再试一次" to Ancient.Cinnabar
            }
            Text(txt, fontSize = 20.sp, color = col, fontWeight = FontWeight.SemiBold)
            Text("Ho sentito · 我听到: ${h.firstOrNull() ?: "—"}", color = Ancient.InkSoft)
            Text(e.hanzi, fontSize = 44.sp)
            Text(e.pinyin, fontSize = 20.sp, color = Ancient.Cinnabar)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BiOutlined("Ascolta", "听") { voice.speak(e.hanzi) }
            BiButton("Avanti", "下一个", container = Ancient.Indigo) { idx++ }
        }
    }
}
