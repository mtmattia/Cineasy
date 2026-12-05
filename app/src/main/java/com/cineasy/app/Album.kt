package com.cineasy.app

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

fun Rarity.color(): Color = when (this) {
    Rarity.LOCKED -> Ancient.Mist
    Rarity.COMMON -> Ancient.InkSoft
    Rarity.BRONZE -> Color(0xFFA0643A)
    Rarity.SILVER -> Color(0xFF8E9AA6)
    Rarity.GOLD -> Ancient.Ochre
    Rarity.JADE -> Ancient.Jade
}

/** Album delle carte: ogni carattere, parola o frase è una carta da scoprire e far crescere di rarità. */
@Composable
fun AlbumScreen(course: Course, voice: ChineseVoice, progress: Progress, back: () -> Unit) {
    val cards = remember(progress.version) { progress.cards() }
    var open by remember { mutableStateOf<Entry?>(null) }
    val all = remember { course.allEntries() }
    val found = all.count { it.hanzi in cards }
    val firstLesson = remember { all.associate { it.hanzi to it.lesson } }
    val byRarity = all.groupingBy { Rarity.of(cards[it.hanzi]?.box) }.eachCount()

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                BiOutlined("Indietro", "返回", onClick = back)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Album · 图鉴", fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                    Text("Carte trovate $found / ${all.size}", fontSize = 13.sp, color = Ancient.InkSoft)
                }
            }
            LazyVerticalGrid(
                GridCells.Adaptive(96.dp), Modifier.fillMaxSize(),
                contentPadding = PaddingValues(12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    SoftCard(Modifier.fillMaxWidth(), color = Ancient.Mist) {
                        Text("Ogni voce che impari è una carta. Ripassandola sale di rarità:", fontSize = 13.sp, color = Ancient.InkSoft)
                        Spacer(Modifier.size(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Rarity.entries.drop(1).forEach { r ->
                                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                                    Box(Modifier.size(18.dp).background(r.color(), RoundedCornerShape(5.dp)))
                                    Text(r.it, fontSize = 11.sp)
                                    Text("${byRarity[r] ?: 0}", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
                course.lezioni.forEach { l ->
                    val es = l.entries().filter { e -> firstLesson[e.hanzi] == l.n }.distinctBy { it.hanzi }
                    item(span = { GridItemSpan(maxLineSpan) }, key = "h${l.n}") {
                        val got = es.count { it.hanzi in cards }
                        Text("Lezione ${l.n} · ${l.titolo}  ($got/${es.size})", fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 8.dp),
                            color = if (got == es.size) Ancient.Jade else Ancient.Ink)
                    }
                    items(es, key = { "e" + it.hanzi }) { e ->
                        val r = Rarity.of(cards[e.hanzi]?.box)
                        CollectCard(e, r, Modifier.clickable(enabled = r != Rarity.LOCKED) { open = e; voice.speak(e.hanzi) })
                    }
                }
            }
        }
        open?.let { e ->
            val r = Rarity.of(cards[e.hanzi]?.box)
            Box(Modifier.fillMaxSize().background(Ancient.Ink.copy(alpha = 0.5f)).clickable { open = null },
                contentAlignment = Alignment.Center) {
                SoftCard(Modifier.padding(28.dp).border(BorderStroke(4.dp, r.color()), RoundedCornerShape(24.dp))) {
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("${r.it} · ${r.zh}", color = r.color(), fontWeight = FontWeight.Bold)
                        Text(e.emoji, fontSize = 44.sp)
                        Text(e.hanzi, fontSize = 56.sp)
                        Text(e.pinyin, fontSize = 22.sp, color = Ancient.Cinnabar)
                        Text(e.meaning, fontSize = 18.sp, textAlign = TextAlign.Center)
                        if (e.logic.isNotEmpty()) Text(e.logic, fontSize = 14.sp, color = Ancient.InkSoft, textAlign = TextAlign.Center)
                        Spacer(Modifier.size(10.dp))
                        BiButton("Ascolta", "听", container = Ancient.Indigo) { voice.speak(e.hanzi) }
                    }
                }
            }
        }
    }
}

@Composable
fun CollectCard(e: Entry, r: Rarity, modifier: Modifier = Modifier) {
    val locked = r == Rarity.LOCKED
    Box(
        modifier.aspectRatio(0.72f)
            .background(if (locked) Ancient.Mist else Ancient.Paper, RoundedCornerShape(14.dp))
            .border(BorderStroke(if (locked) 1.dp else 3.dp, r.color()), RoundedCornerShape(14.dp))
            .padding(6.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (locked) Text("？", fontSize = 30.sp, color = Ancient.InkSoft)
        else Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(e.emoji, fontSize = 20.sp)
            Text(e.hanzi, fontSize = if (e.hanzi.length <= 2) 28.sp else 16.sp, maxLines = 2, textAlign = TextAlign.Center)
            Text(e.meaning, fontSize = 10.sp, maxLines = 1, color = Ancient.InkSoft, textAlign = TextAlign.Center)
        }
    }
}
