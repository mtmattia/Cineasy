package com.cineasy.app

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private enum class QType(val skill: Skill, val it: String, val zh: String) {
    LEGGI(Skill.SCRITTO, "Che cosa significa?", "什么意思？"),
    TROVA(Skill.SCRITTO, "Quale carattere è?", "哪个字？"),
    ASCOLTA(Skill.ASCOLTO, "Che cosa hai sentito?", "你听到了什么？"),
}

private data class TQ(val type: QType, val target: Entry, val options: List<Entry>)

private const val N_QUESTIONS = 10

/** Test: 10 domande miste, nessun aiuto, punteggio salvato. */
@Composable
fun TestScreen(course: Course, voice: ChineseVoice, progress: Progress, back: () -> Unit) {
    val pool = remember { course.practicePool(progress.cards().keys) }
    val questions = remember {
        List(N_QUESTIONS) {
            val t = pool.random()
            val opts = (pool.filter { it.hanzi != t.hanzi && it.meaning != t.meaning }.shuffled().take(3) + t).shuffled()
            TQ(QType.entries.random(), t, opts)
        }
    }
    var i by remember { mutableIntStateOf(0) }
    val answers = remember { mutableListOf<Pair<QType, Boolean>>() }
    var chosen by remember(i) { mutableStateOf<Entry?>(null) }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            BiOutlined("Esci", "退出", onClick = back)
            Spacer(Modifier.width(12.dp))
            Column {
                Text("Test", fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                Text("测验 · ${minOf(i + 1, N_QUESTIONS)}/$N_QUESTIONS", fontSize = 13.sp, color = Ancient.InkSoft)
            }
        }
        LinearProgressIndicator(progress = { i / N_QUESTIONS.toFloat() },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp), color = Ancient.Cinnabar, trackColor = Ancient.Mist)
        AnimatedContent(i, transitionSpec = { fadeIn(tween(350)) togetherWith fadeOut(tween(200)) }, label = "q") { k ->
            if (k >= N_QUESTIONS) TestResult(answers, progress, back)
            else {
                val q = questions[k]
                LaunchedEffect(k) { if (q.type == QType.ASCOLTA) voice.speak(q.target.hanzi) }
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Bi(q.type.it, q.type.zh)
                    SoftCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                            when (q.type) {
                                QType.LEGGI -> Text(q.target.hanzi, fontSize = 56.sp)
                                QType.TROVA -> { Text(q.target.emoji, fontSize = 44.sp); Text(q.target.meaning, fontSize = 20.sp) }
                                QType.ASCOLTA -> { Text("👂", fontSize = 52.sp); BiOutlined("Riascolta", "再听") { voice.speak(q.target.hanzi) } }
                            }
                        }
                    }
                    q.options.forEach { o ->
                        val bg = when {
                            chosen == null -> Ancient.Paper
                            o == q.target -> Ancient.Jade.copy(alpha = 0.35f)
                            o == chosen -> Ancient.Cinnabar.copy(alpha = 0.3f)
                            else -> Ancient.Paper
                        }
                        SoftCard(Modifier.fillMaxWidth().clickable(enabled = chosen == null) {
                            chosen = o
                            val ok = o == q.target
                            answers.add(q.type to ok)
                            progress.record(q.type.skill, ok)
                        }, color = bg) {
                            val label = if (q.type == QType.TROVA) o.hanzi else "${o.emoji}  ${o.meaning}"
                            Text(label, fontSize = if (q.type == QType.TROVA) 30.sp else 17.sp,
                                modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                        }
                    }
                    if (chosen != null) {
                        Text("${q.target.hanzi}  ${q.target.pinyin}  ·  ${q.target.meaning}", fontSize = 17.sp, textAlign = TextAlign.Center)
                        BiButton("Avanti", "下一个", container = Ancient.Indigo) { i++ }
                    }
                }
            }
        }
    }
}

@Composable
private fun TestResult(answers: List<Pair<QType, Boolean>>, progress: Progress, back: () -> Unit) {
    val right = answers.count { it.second }
    val pct = if (answers.isEmpty()) 0 else right * 100 / answers.size
    LaunchedEffect(Unit) { progress.addTest(pct) }
    fun acc(s: Skill): String {
        val a = answers.filter { it.first.skill == s }
        return if (a.isEmpty()) "—" else "${a.count { it.second } * 100 / a.size}%"
    }
    Column(Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically)) {
        Text(when { pct >= 90 -> "🏆"; pct >= 70 -> "🏮"; pct >= 50 -> "🌱"; else -> "🍵" }, fontSize = 64.sp)
        Text("$pct%", fontSize = 56.sp, color = Ancient.Cinnabar, fontWeight = FontWeight.Bold)
        Text("$right / ${answers.size} giuste · 对了", fontSize = 17.sp)
        Text("Scritto · 书写 ${acc(Skill.SCRITTO)}   ·   Ascolto · 听力 ${acc(Skill.ASCOLTO)}", color = Ancient.InkSoft)
        BiButton("Torna alla home", "返回首页", onClick = back)
    }
}
