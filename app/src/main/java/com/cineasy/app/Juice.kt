package com.cineasy.app

import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

/** Ricompense visibili: "+12 XP 🔥x3", missioni compiute, livello nuovo. Suono e vibrazione brevi. */
@Composable
fun BoxScope.RewardOverlay(progress: Progress) {
    val ev = progress.reward
    val view = LocalView.current
    val tones = remember { runCatching { ToneGenerator(AudioManager.STREAM_MUSIC, 30) }.getOrNull() }
    DisposableEffect(Unit) { onDispose { tones?.release() } }

    var pill by remember { mutableStateOf<RewardEvent?>(null) }
    var banner by remember { mutableStateOf<RewardEvent?>(null) }
    var levelUp by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(ev?.id) {
        val e = ev ?: return@LaunchedEffect
        val sound = progress.sounds
        if (e.answer) {
            if (e.ok) {
                if (sound) tones?.startTone(if (e.combo >= 5) ToneGenerator.TONE_PROP_BEEP2 else ToneGenerator.TONE_PROP_BEEP, 90)
                view.performHapticFeedback(if (Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.VIRTUAL_KEY)
            } else {
                if (sound) tones?.startTone(ToneGenerator.TONE_PROP_NACK, 160)
                view.performHapticFeedback(if (Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.REJECT else HapticFeedbackConstants.LONG_PRESS)
            }
        }
        if (e.quest != null || e.chest) {
            banner = e
            if (sound) tones?.startTone(ToneGenerator.TONE_PROP_ACK, 200)
        }
        e.levelUp?.let { levelUp = it }
        if (e.gain > 0 && e.quest == null) {
            pill = e
            delay(1100)
            if (pill?.id == e.id) pill = null
        }
    }
    LaunchedEffect(banner?.id) { val id = banner?.id ?: return@LaunchedEffect; delay(2800); if (banner?.id == id) banner = null }

    // "+12 XP 🔥x3"
    AnimatedVisibility(
        visible = pill != null, modifier = Modifier.align(Alignment.TopCenter).padding(top = 64.dp),
        enter = fadeIn() + scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy)),
        exit = fadeOut() + slideOutVertically { -it },
    ) {
        val e = pill ?: return@AnimatedVisibility
        Row(
            Modifier.background(if (e.combo >= 5) Ancient.Cinnabar else Ancient.Ochre, RoundedCornerShape(50))
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(if (e.newCard) "🎴 +${e.gain} XP" else "+${e.gain} XP", color = Ancient.Paper, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            if (e.combo >= 2) {
                Spacer(Modifier.width(10.dp))
                Text("🔥 x${e.combo}", color = Ancient.Paper, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            }
        }
    }

    // Missione compiuta / forziere
    AnimatedVisibility(
        visible = banner != null, modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp),
        enter = slideInVertically { it } + fadeIn(), exit = slideOutVertically { it } + fadeOut(),
    ) {
        val e = banner ?: return@AnimatedVisibility
        SoftCard(Modifier.fillMaxWidth().clickable { banner = null }, color = Ancient.Jade) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(if (e.chest) "🎁" else e.quest?.emoji ?: "🏮", fontSize = 34.sp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Missione compiuta! · 任务完成", color = Ancient.Paper, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    e.quest?.let { Text("${it.it} · +${Rewards.XP_QUEST} XP", color = Ancient.Paper, fontSize = 14.sp) }
                    if (e.chest) Text("Tutte e tre! Forziere del giorno +${Rewards.XP_CHEST} XP · 宝箱",
                        color = Ancient.Paper, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }

    // Livello nuovo: resta finché non tocchi
    AnimatedVisibility(
        visible = levelUp != null, modifier = Modifier.fillMaxSize(),
        enter = fadeIn(), exit = fadeOut(),
    ) {
        val lv = levelUp ?: return@AnimatedVisibility
        val (t, zh) = Rewards.title(lv)
        Box(Modifier.fillMaxSize().background(Ancient.Ink.copy(alpha = 0.55f)).clickable { levelUp = null },
            contentAlignment = Alignment.Center) {
            SoftCard(Modifier.padding(32.dp)) {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("🎉", fontSize = 64.sp)
                    Text("Livello $lv!", fontSize = 30.sp, fontWeight = FontWeight.Bold, color = Ancient.Cinnabar)
                    Text("升级了 · 第${lv}级", fontSize = 16.sp, color = Ancient.InkSoft)
                    Spacer(Modifier.size(8.dp))
                    Text("$t · $zh", fontSize = 20.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
                    Spacer(Modifier.size(12.dp))
                    Text("Tocca per continuare · 继续", fontSize = 13.sp, color = Ancient.InkSoft)
                }
            }
        }
    }
}
