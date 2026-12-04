package com.cineasy.app

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.delay

/**
 * Mini-storia: i quadri scorrono da soli e alla fine si sente la battuta in cinese.
 * Con [reveal] = false il testo cinese non compare mai: prima si ascolta, poi si legge.
 */
@Composable
fun ScenePlayer(e: Entry, voice: ChineseVoice, run: Int, reveal: Boolean, onEnd: () -> Unit = {}) {
    var step by remember(e) { mutableIntStateOf(0) }
    LaunchedEffect(e, run) {
        step = 0
        while (step < e.scene.size) { delay(2200); step++ }
        voice.speak(e.hanzi)
        onEnd()
    }
    AnimatedContent(
        targetState = step,
        transitionSpec = { (fadeIn(tween(500)) + scaleIn(tween(500), 0.9f)) togetherWith fadeOut(tween(300)) },
        label = "scene",
    ) { s ->
        Column(Modifier.fillMaxWidth().heightIn(min = 220.dp), horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center) {
            when {
                s < e.scene.size -> {
                    Text(e.scene[s].emoji, fontSize = 72.sp)
                    Spacer(Modifier.size(12.dp))
                    Text(e.scene[s].testo, fontSize = 19.sp, textAlign = TextAlign.Center)
                }
                reveal -> {
                    Text(e.emoji, fontSize = 44.sp)
                    Text(e.hanzi, fontSize = 52.sp, color = Ancient.Cinnabar)
                    Text(e.pinyin, fontSize = 22.sp)
                    Text(e.meaning, fontSize = 17.sp, color = Ancient.InkSoft)
                }
                else -> {
                    Text("👂", fontSize = 64.sp)
                    Spacer(Modifier.size(8.dp))
                    Text("Ascolta… · 听…", fontSize = 19.sp, color = Ancient.InkSoft)
                }
            }
        }
    }
}

@Composable
fun SceneDialog(e: Entry, voice: ChineseVoice, close: () -> Unit) {
    var run by remember { mutableIntStateOf(0) }
    Dialog(onDismissRequest = close, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        SoftCard(Modifier.fillMaxWidth().padding(20.dp)) {
            ScenePlayer(e, voice, run, reveal = true)
            Spacer(Modifier.size(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
                BiButton("Rivedi", "再看", container = Ancient.Jade) { run++ }
                BiButton("Ascolta", "听") { voice.speak(e.hanzi) }
                BiOutlined("Chiudi", "关闭", onClick = close)
            }
        }
    }
}
