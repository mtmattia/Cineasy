package com.cineasy.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

/** Scheda aggiornamenti: appare in home solo quando serve; l'opzione automatica si cambia qui. */
@Composable
fun UpdateCard(updater: Updater, progress: Progress) {
    val scope = rememberCoroutineScope()
    val st = updater.state
    val auto = progress.autoUpdate.also { progress.version }

    SoftCard(Modifier.fillMaxWidth(), color = if (st == Updater.State.AVAILABLE || st == Updater.State.READY) Ancient.Mist else Ancient.Paper) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Aggiornamenti · 更新", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Text("Versione 0.1.${updater.current}", fontSize = 12.sp, color = Ancient.InkSoft)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Switch(checked = auto, onCheckedChange = { progress.autoUpdate = it },
                    colors = SwitchDefaults.colors(checkedTrackColor = Ancient.Jade))
                Text("Automatico · 自动", fontSize = 10.sp, color = Ancient.InkSoft)
            }
        }
        Spacer(Modifier.size(6.dp))
        when (st) {
            Updater.State.CHECKING -> Text("Controllo… · 检查中", fontSize = 14.sp, color = Ancient.InkSoft)
            Updater.State.UPTODATE -> Text("Sei aggiornato ✔ · 已是最新", fontSize = 14.sp, color = Ancient.Jade)
            Updater.State.ERROR -> Text("Non riesco a controllare: sei online? · 检查失败", fontSize = 14.sp, color = Ancient.Cinnabar)
            Updater.State.AVAILABLE -> {
                val u = updater.update!!
                Text("Nuova versione 0.1.${u.version} · 有新版本", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Ancient.Cinnabar)
                if (u.notes.isNotBlank()) Text(u.notes.lines().first(), fontSize = 13.sp, color = Ancient.InkSoft)
                Spacer(Modifier.size(6.dp))
                BiButton("Scarica", "下载", Modifier.fillMaxWidth(), container = Ancient.Jade) { scope.launch { updater.download() } }
            }
            Updater.State.DOWNLOADING -> {
                Text("Scarico… ${updater.percent}% · 下载中", fontSize = 14.sp)
                LinearProgressIndicator(progress = { updater.percent / 100f }, modifier = Modifier.fillMaxWidth(),
                    color = Ancient.Cinnabar, trackColor = Ancient.Mist)
            }
            Updater.State.READY -> {
                if (!updater.canInstall()) {
                    Text("Android chiede un permesso una tantum: consenti a Cinese a mattoni di installare app, poi torna qui.",
                        fontSize = 13.sp, color = Ancient.InkSoft)
                }
                BiButton("Installa", "安装", Modifier.fillMaxWidth()) { updater.install() }
            }
            Updater.State.IDLE -> BiOutlined("Controlla ora", "检查更新", Modifier.fillMaxWidth()) { scope.launch { updater.check() } }
        }
    }
}
