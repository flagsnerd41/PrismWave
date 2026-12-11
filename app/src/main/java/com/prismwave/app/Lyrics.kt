package com.prismwave.app

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

// ms = -1 means the lyrics are not synced (plain text only)
class LyricLine(val ms: Long, val text: String, val words: List<LyricWord>? = null)

// look of the lyrics page and the sync fix for each song
object LyricsPrefs {
    private var p: SharedPreferences? = null
    var size by mutableStateOf(1)
    var center by mutableStateOf(false)
    var textGlow by mutableStateOf(true)
    var textBlur by mutableStateOf(true)

    fun init(ctx: Context) {
        if (p != null) return
        val sp = ctx.applicationContext.getSharedPreferences("prismwave_lyrics", Context.MODE_PRIVATE)
        p = sp
        size = sp.getInt("size", 1).coerceIn(0, 2)
        center = sp.getBoolean("center", false)
        textGlow = sp.getBoolean("textGlow", true)
        textBlur = sp.getBoolean("textBlur", true)
    }

    fun save() {
        p?.edit()?.putInt("size", size)?.putBoolean("center", center)?.putBoolean("textGlow", textGlow)?.putBoolean("textBlur", textBlur)?.apply()
    }

    fun offset(id: String): Long = p?.getLong("off_" + id, 0L) ?: 0L

    fun setOffset(id: String, v: Long) {
        p?.edit()?.putLong("off_" + id, v)?.apply()
    }
}

object Lyrics {
    private val cache = HashMap<String, List<LyricLine>>()
    private val timeTag = Regex("\\[(\\d+):(\\d+(?:\\.\\d+)?)\\]")
    private var dir: File? = null

    // lyrics are also kept on the phone, so they show at once and work offline
    fun init(ctx: Context) {
        if (dir != null) return
        val d = File(ctx.applicationContext.cacheDir, "lyrics3")
        d.mkdirs()
        dir = d
    }

    private fun fileFor(id: String): File? =
        dir?.let { File(it, id.replace(Regex("[^A-Za-z0-9_-]"), "_") + ".json") }

    private fun load(id: String): List<LyricLine>? {
        val f = fileFor(id) ?: return null
        if (!f.exists()) return null
        return try {
            val arr = JSONArray(f.readText())
            val out = ArrayList<LyricLine>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONArray(i)
                var ws: List<LyricWord>? = null
                if (o.length() > 2) {
                    val wa = o.getJSONArray(2)
                    val tmp = ArrayList<LyricWord>()
                    for (k in 0 until wa.length()) {
                        val w = wa.getJSONArray(k)
                        tmp.add(LyricWord(w.getLong(0), w.getLong(1), w.getString(2)))
                    }
                    if (tmp.isNotEmpty()) ws = tmp
                }
                out.add(LyricLine(o.getLong(0), o.getString(1), ws))
            }
            if (out.isEmpty()) null else out
        } catch (e: Exception) {
            null
        }
    }

    private fun save(id: String, lines: List<LyricLine>) {
        val f = fileFor(id) ?: return
        try {
            val arr = JSONArray()
            for (l in lines) {
                val row = JSONArray().put(l.ms).put(l.text)
                val ws = l.words
                if (ws != null) {
                    val wa = JSONArray()
                    for (w in ws) wa.put(JSONArray().put(w.startMs).put(w.endMs).put(w.text))
                    row.put(wa)
                }
                arr.put(row)
            }
            f.writeText(arr.toString())
        } catch (e: Exception) {
        }
    }

    private fun enc(s: String): String = URLEncoder.encode(s, "UTF-8")

    private fun get(url: String): String? {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 8000
        c.readTimeout = 8000
        c.setRequestProperty("User-Agent", "PrismWave/1.0")
        return try {
            if (c.responseCode == 200) c.inputStream.bufferedReader().readText() else null
        } finally {
            c.disconnect()
        }
    }

    private fun parse(lrc: String): List<LyricLine> {
        val out = ArrayList<LyricLine>()
        for (raw in lrc.lines()) {
            val tags = timeTag.findAll(raw).toList()
            if (tags.isEmpty()) continue
            val text = raw.replace(timeTag, "").trim()
            for (m in tags) {
                val t = ((m.groupValues[1].toLong() * 60 + m.groupValues[2].toDouble()) * 1000).toLong()
                out.add(LyricLine(t, text))
            }
        }
        return out.sortedBy { it.ms }
    }

    private fun fromObj(o: JSONObject): List<LyricLine> {
        val synced = o.optString("syncedLyrics", "")
        if (synced.isNotBlank() && synced != "null") {
            val p = parse(synced)
            if (p.isNotEmpty()) return p
        }
        val plain = o.optString("plainLyrics", "")
        if (plain.isNotBlank() && plain != "null") return plain.lines().map { LyricLine(-1L, it.trim()) }
        return emptyList()
    }

    private val junk = Regex(
        "(?i)\\b(official( music)? (video|audio)|lyrics?( video)?|music video|visuali[sz]er|remaster(ed)?( \\d{4})?|hd|hq|4k)\\b"
    )
    private val featPart = Regex("(?i)\\s+(feat\\.?|ft\\.?)\\s+.*$")

    private fun clean(raw: String): String {
        var t = raw.replace(Regex("\\(.*?\\)|\\[.*?\\]"), " ")
        t = t.replace(junk, " ").replace(featPart, "")
        t = t.replace(Regex("\\s+"), " ").trim().trim('-', '|', ' ')
        return t
    }

    // titles and artists to try, YouTube uploads are often named "Artist - Song"
    private fun candidates(song: Song): List<Pair<String, String>> {
        val artist = song.artist.replace(" - Topic", "").replace(Regex("(?i)vevo$"), "").trim()
        val title = clean(song.title).ifEmpty { song.title }
        val out = ArrayList<Pair<String, String>>()
        out.add(Pair(title, artist))
        val i = title.indexOf(" - ")
        if (i > 0) {
            val left = title.substring(0, i).trim()
            val right = title.substring(i + 3).trim()
            if (left.isNotEmpty() && right.isNotEmpty()) {
                out.add(Pair(right, left))
                out.add(Pair(left, right))
            }
        }
        return out.distinct()
    }

    suspend fun fetch(song: Song): List<LyricLine> = withContext(Dispatchers.IO) {
        cache[song.id]?.let { return@withContext it }
        load(song.id)?.let {
            cache[song.id] = it
            return@withContext it
        }
        val cands = candidates(song)
        var best: List<LyricLine> = emptyList()
        // 1) real word-by-word lyrics (Apple Music style files from BetterLyrics)
        try {
            for ((t, a) in cands.take(2)) {
                val q = "s=" + enc(t) + "&a=" + enc(a) + (if (song.seconds > 1) "&d=" + song.seconds else "")
                val body = get("https://lyrics-api.boidu.dev/getLyrics?" + q) ?: continue
                val ttml = JSONObject(body).optString("ttml", "")
                if (ttml.isBlank()) continue
                val r = Ttml.parse(ttml)
                if (r.count { it.words != null } >= 3) {
                    best = r
                    break
                }
            }
        } catch (e: Exception) {
        }
        if (best.isNotEmpty()) {
            cache[song.id] = best
            save(song.id, best)
            return@withContext best
        }
        // 2) line-by-line lyrics from LRCLIB
        try {
            for ((t, a) in cands) {
                val q = "track_name=" + enc(t) + "&artist_name=" + enc(a) +
                    (if (song.seconds > 1) "&duration=" + song.seconds else "")
                val body = get("https://lrclib.net/api/get?" + q) ?: continue
                val r = fromObj(JSONObject(body))
                if (r.isNotEmpty()) {
                    best = r
                    if (r[0].ms >= 0) break
                }
            }
            if (best.isEmpty() || best[0].ms < 0) {
                val queries = ArrayList<String>()
                for ((t, a) in cands) queries.add("q=" + enc(a + " " + t))
                queries.add("track_name=" + enc(cands[0].first))
                for (qq in queries) {
                    val body = get("https://lrclib.net/api/search?" + qq) ?: continue
                    val arr = JSONArray(body)
                    var pick: List<LyricLine> = emptyList()
                    var pickScore = -1
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        val r = fromObj(o)
                        if (r.isEmpty()) continue
                        val synced = r[0].ms >= 0
                        val d = o.optDouble("duration", -1.0)
                        val close = d > 0 && song.seconds > 1 && kotlin.math.abs(d - song.seconds) <= 4
                        val score = (if (synced) 2 else 0) + (if (close) 3 else 0)
                        if (score > pickScore) {
                            pickScore = score
                            pick = r
                        }
                    }
                    if (pick.isNotEmpty() && (best.isEmpty() || (pick[0].ms >= 0 && best[0].ms < 0))) best = pick
                    if (best.isNotEmpty() && best[0].ms >= 0) break
                }
            }
        } catch (e: Exception) {
        }
        if (best.isNotEmpty()) best = withPauseDots(best)
        if (best.isNotEmpty()) cache[song.id] = best
        if (best.isNotEmpty()) save(song.id, best)
        best
    }
}
