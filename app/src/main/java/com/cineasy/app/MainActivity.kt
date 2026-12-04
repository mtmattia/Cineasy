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
    DisposableEffect(Unit) { onDispose { voice.shutdown() } }
    // Schermate: "home", "lesson:N", "session", "tones"
    var route by rememberSaveable { mutableStateOf("home") }
    BackHandler(enabled = route != "home") { route = "home" }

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
                    lesson != null -> LessonScreen(lesson, course, voice, home)
                    r == "session" -> SessionScreen(course, voice, progress, home)
                    r == "tones" -> ToneScreen(voice, home)
                    else -> Home(course, voice, progress) { route = it }
                }
            }
        }
    }
}

@Composable
fun Home(course: Course, voice: ChineseVoice, progress: Progress, go: (String) -> Unit) {
    val ctx = LocalContext.current
    val today = progress.today()
    val cards = remember(progress.version) { progress.cards() }
    val due = cards.count { it.value.due <= today }
    val learned = cards.size
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column(Modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("汉字积木", fontSize = 40.sp, color = Ancient.Cinnabar, fontWeight = FontWeight.Bold)
                Text("Cinese a mattoni", fontSize = 20.sp, color = Ancient.Ink)
                Text("Poche cose per volta: prima il perché, poi ascolta e ripeti.", fontSize = 14.sp, color = Ancient.InkSoft)
            }
        }
        item {
            SoftCard(Modifier.fillMaxWidth(), color = Ancient.Paper) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Oggi · 今天", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Ancient.Cinnabar)
                        Text("🔥 ${progress.streak()} giorni di fila · 连续${progress.streak()}天", fontSize = 16.sp)
                        Text("Da ripassare · 复习: $due   ·   Imparate · 学会: $learned", fontSize = 14.sp, color = Ancient.InkSoft)
                        if (progress.doneToday()) Text("Sessione di oggi fatta ✔ · 今天完成了", fontSize = 14.sp, color = Ancient.Jade)
                    }
                    Text("🏮", fontSize = 40.sp)
                }
                Spacer(Modifier.size(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BiButton("Sessione 10 min", "十分钟练习") { go("session") }
                    BiButton("Toni", "声调", container = Ancient.Jade) { go("tones") }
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
        items(course.lezioni, key = { it.n }) { l ->
            SoftCard(Modifier.fillMaxWidth().clickable { go("lesson:${l.n}") }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(52.dp).background(Ancient.Cinnabar, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) { Text("${l.n}", color = Ancient.Paper, fontSize = 22.sp, fontWeight = FontWeight.Bold) }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Lezione ${l.n} · ${l.titolo}", fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                        Text("第${l.n}课", fontSize = 13.sp, color = Ancient.InkSoft)
                        Text(l.caratteri.joinToString(" ") { it.hanzi }, fontSize = 22.sp, color = Ancient.Indigo)
                    }
                }
            }
        }
    }
}
