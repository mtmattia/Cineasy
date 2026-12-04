package com.cineasy.app

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

@Serializable private data class GhAsset(val name: String, val browser_download_url: String, val size: Long = 0)
@Serializable private data class GhRelease(val tag_name: String, val name: String? = null, val body: String? = null,
                                           val assets: List<GhAsset> = emptyList())

data class Update(val version: Int, val tag: String, val notes: String, val url: String)

/** Numero di build dal tag "v0.1.N" (l'ultimo numero). */
fun versionOf(tag: String): Int = tag.substringAfterLast('.').filter { it.isDigit() }.toIntOrNull() ?: 0

/** Aggiornamento dalle release GitHub del repo. Android non permette l'installazione silenziosa: l'utente tocca "Installa". */
class Updater(private val ctx: Context, private val prefs: Progress) {
    enum class State { IDLE, CHECKING, AVAILABLE, UPTODATE, DOWNLOADING, READY, ERROR }

    var state by mutableStateOf(State.IDLE); private set
    var update by mutableStateOf<Update?>(null); private set
    var percent by mutableStateOf(0); private set

    private val json = Json { ignoreUnknownKeys = true }
    private var apk: File? = null

    val current: Int = runCatching {
        val pi = ctx.packageManager.getPackageInfo(ctx.packageName, 0)
        if (Build.VERSION.SDK_INT >= 28) pi.longVersionCode.toInt() else @Suppress("DEPRECATION") pi.versionCode
    }.getOrDefault(0)

    /** Controllo automatico all'avvio, al massimo ogni 6 ore e solo se l'opzione è attiva. */
    suspend fun autoCheck() {
        if (!prefs.autoUpdate) return
        if (System.currentTimeMillis() - prefs.lastUpdateCheck < 6 * 3600_000L) return
        check(silent = true)
    }

    suspend fun check(silent: Boolean = false) {
        if (state == State.CHECKING || state == State.DOWNLOADING) return
        state = State.CHECKING
        runCatching {
            withContext(Dispatchers.IO) {
                val c = URL(RELEASE_API).openConnection() as HttpURLConnection
                c.connectTimeout = 10_000; c.readTimeout = 10_000
                c.setRequestProperty("Accept", "application/vnd.github+json")
                try {
                    if (c.responseCode != 200) error("HTTP ${c.responseCode}")
                    json.decodeFromString(GhRelease.serializer(), c.inputStream.bufferedReader().readText())
                } finally { c.disconnect() }
            }
        }.onSuccess { r ->
            prefs.lastUpdateCheck = System.currentTimeMillis()
            val a = r.assets.firstOrNull { it.name.endsWith(".apk") }
            val v = versionOf(r.tag_name)
            if (a != null && v > current) { update = Update(v, r.tag_name, r.body.orEmpty(), a.browser_download_url); state = State.AVAILABLE }
            else state = if (silent) State.IDLE else State.UPTODATE
        }.onFailure { state = if (silent) State.IDLE else State.ERROR }
    }

    suspend fun download() {
        val u = update ?: return
        state = State.DOWNLOADING; percent = 0
        runCatching {
            withContext(Dispatchers.IO) {
                val dir = File(ctx.cacheDir, "updates").apply { mkdirs(); listFiles()?.forEach { it.delete() } }
                val f = File(dir, "cineasy.apk")
                val c = URL(u.url).openConnection() as HttpURLConnection   // segue i redirect di GitHub
                c.connectTimeout = 15_000; c.readTimeout = 30_000
                try {
                    if (c.responseCode != 200) error("HTTP ${c.responseCode}")
                    val total = c.contentLengthLong
                    c.inputStream.use { inp -> f.outputStream().use { out ->
                        val buf = ByteArray(32 * 1024); var done = 0L
                        while (true) {
                            val n = inp.read(buf); if (n < 0) break
                            out.write(buf, 0, n); done += n
                            if (total > 0) percent = (done * 100 / total).toInt()
                        }
                    } }
                } finally { c.disconnect() }
                f
            }
        }.onSuccess { apk = it; state = State.READY }.onFailure { state = State.ERROR }
    }

    fun canInstall(): Boolean = Build.VERSION.SDK_INT < 26 || ctx.packageManager.canRequestPackageInstalls()

    /** Apre l'installazione; se manca il permesso "installa app sconosciute" apre prima quella schermata. */
    fun install() {
        val f = apk ?: return
        if (!canInstall()) {
            ctx.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${ctx.packageName}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            return
        }
        val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.files", f)
        ctx.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    companion object {
        const val RELEASE_API = "https://api.github.com/repos/mtmattia/Cineasy/releases/latest"
    }
}
