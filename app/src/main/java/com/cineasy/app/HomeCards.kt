package com.cineasy.app

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** In cima alla home: livello, XP, serie e un solo grande tasto per giocare. */
@Composable
fun PlayCard(progress: Progress, due: Int, newLeft: Int, go: (String) -> Unit) {
    val xp = remember(progress.version) { progress.xp }
    val lv = Rewards.level(xp)
    val (title, zh) = Rewards.title(lv)
    val from = Rewards.xpFor(lv)
    val to = Rewards.xpFor(lv + 1)
    val doneToday = progress.doneToday()
    val streak = progress.streak()
    SoftCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(56.dp).background(Ancient.Cinnabar, CircleShape), contentAlignment = Alignment.Center) {
                Text("$lv", color = Ancient.Paper, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("$title · $zh", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text("Livello $lv · ${xp - from}/${to - from} XP", fontSize = 13.sp, color = Ancient.InkSoft)
                Spacer(Modifier.size(4.dp))
                LinearProgressIndicator(
                    progress = { (xp - from).toFloat() / (to - from) },
                    modifier = Modifier.fillMaxWidth().height(8.dp),
                    color = Ancient.Ochre, trackColor = Ancient.Mist, drawStopIndicator = {},
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(if (streak > 0) "🔥" else "🪵", fontSize = 26.sp)
                Text("$streak", fontSize = 16.sp, fontWeight = FontWeight.Bold,
                    color = if (doneToday) Ancient.Cinnabar else Ancient.InkSoft)
            }
        }
        Spacer(Modifier.size(12.dp))
        val (label, sub) = when {
            !doneToday && streak > 0 -> "Gioca e salva la serie" to "今天还没练习 · non perdere i $streak giorni"
            !doneToday -> "Gioca ora" to "开始 · ${minOf(due, 15)} ripassi + ${minOf(newLeft, 5)} carte nuove"
            else -> "Un'altra partita" to "再玩一次 · sessione fatta, prova un gioco"
        }
        BiButton(label, sub, Modifier.fillMaxWidth().height(64.dp), container = Ancient.Cinnabar) {
            go(if (doneToday && due == 0) "games" else "session")
        }
    }
}

/** Le tre missioni del giorno con la barra di avanzamento; tutte e tre aprono il forziere. */
@Composable
fun QuestCard(quests: List<Pair<Quest, Boolean>>, c: DayCounters) {
    val all = quests.all { it.second }
    SoftCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Missioni di oggi · 今日任务", fontSize = 16.sp, fontWeight = FontWeight.Bold,
                color = Ancient.Cinnabar, modifier = Modifier.weight(1f))
            Text(if (all) "🎁 ✔" else "🎁 +${Rewards.XP_CHEST}", fontSize = 15.sp,
                color = if (all) Ancient.Jade else Ancient.InkSoft)
        }
        Spacer(Modifier.size(8.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            quests.forEach { (q, done) ->
                val have = minOf(c.get(q.kind), q.goal)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(if (done) "✅" else q.emoji, fontSize = 22.sp)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Row {
                            Text(q.it, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f),
                                color = if (done) Ancient.InkSoft else Ancient.Ink)
                            Text(if (done) "+${Rewards.XP_QUEST}" else "$have/${q.goal}", fontSize = 13.sp,
                                color = if (done) Ancient.Jade else Ancient.InkSoft)
                        }
                        LinearProgressIndicator(
                            progress = { if (done) 1f else have.toFloat() / q.goal },
                            modifier = Modifier.fillMaxWidth().padding(top = 3.dp).height(6.dp),
                            color = if (done) Ancient.Jade else Ancient.Ochre, trackColor = Ancient.Mist, drawStopIndicator = {},
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ModeTile(emoji: String, name: String, zh: String, detail: String, color: Color, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Row(
        modifier.clip(RoundedCornerShape(24.dp)).background(color).clickable(onClick = onClick).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(emoji, fontSize = 28.sp)
        Spacer(Modifier.width(10.dp))
        Column {
            Text("$name · $zh", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Ancient.Paper)
            Text(detail, fontSize = 12.sp, color = Ancient.Paper.copy(alpha = 0.85f))
        }
    }
}
