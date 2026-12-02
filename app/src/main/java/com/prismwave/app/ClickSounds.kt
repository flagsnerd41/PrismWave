package com.prismwave.app

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import java.io.File
import java.util.Random

/**
 * Soft, satisfying clicks for the speed ruler. The sounds are made by the app itself (a tiny crisp "tick" and a deeper
 * "thock"), so nothing has to be downloaded or bundled. They play on the touch-sound channel and never pause the music.
 */
object ClickSounds {
    private var pool: SoundPool? = null
    private var tickId = 0
    private var thockId = 0
    private var loaded = 0
    private val rnd = Random()

    fun init(ctx: Context) {
        if (pool != null) return
        val app = ctx.applicationContext
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val p = SoundPool.Builder().setMaxStreams(6).setAudioAttributes(attrs).build()
        p.setOnLoadCompleteListener { _, _, status -> if (status == 0) loaded++ }
        pool = p
        Thread {
            try {
                val f1 = File(app.cacheDir, "pw_tick.wav")
                val f2 = File(app.cacheDir, "pw_thock.wav")
                f1.writeBytes(wav(synth(false)))
                f2.writeBytes(wav(synth(true)))
                tickId = p.load(f1.path, 1)
                thockId = p.load(f2.path, 1)
            } catch (e: Exception) {
                // no sound is fine, the ruler still works
            }
        }.start()
    }

    /** a small tick; [major] gives the deeper thock (every 0.5x and on presets) */
    fun tick(major: Boolean = false) {
        val p = pool ?: return
        if (loaded < 2) return
        val rate = 0.93f + rnd.nextFloat() * 0.14f
        val vol = if (major) 0.9f else 0.6f
        p.play(if (major) thockId else tickId, vol, vol, 1, 0, if (major) rate * 0.9f else rate)
    }

    private fun synth(major: Boolean): ShortArray {
        val sr = 44100
        val len = (sr * if (major) 0.075f else 0.026f).toInt()
        val r = Random(if (major) 11L else 7L)
        val out = ShortArray(len)
        var prevNoise = 0f
        for (i in 0 until len) {
            val t = i / sr.toFloat()
            val noise = r.nextFloat() * 2f - 1f
            val hp = noise - prevNoise // differentiated noise = a crisp, bright click
            prevNoise = noise
            val v: Float = if (major) {
                val f = 175f - 55f * (t / 0.075f)
                Math.sin(2.0 * Math.PI * f * t).toFloat() * Math.exp(-t / 0.020).toFloat() * 0.85f +
                    hp * Math.exp(-t / 0.0022).toFloat() * 0.35f +
                    Math.sin(2.0 * Math.PI * 2400.0 * t).toFloat() * Math.exp(-t / 0.004).toFloat() * 0.22f
            } else {
                hp * Math.exp(-t / 0.0032).toFloat() * 0.5f +
                    Math.sin(2.0 * Math.PI * 1700.0 * t).toFloat() * Math.exp(-t / 0.005).toFloat() * 0.45f +
                    Math.sin(2.0 * Math.PI * 420.0 * t).toFloat() * Math.exp(-t / 0.008).toFloat() * 0.25f
            }
            out[i] = (v.coerceIn(-1f, 1f) * 0.85f * 32767f).toInt().toShort()
        }
        return out
    }

    private fun wav(pcm: ShortArray): ByteArray {
        val sr = 44100
        val dataLen = pcm.size * 2
        val b = java.nio.ByteBuffer.allocate(44 + dataLen).order(java.nio.ByteOrder.LITTLE_ENDIAN)
        b.put("RIFF".toByteArray()); b.putInt(36 + dataLen); b.put("WAVE".toByteArray())
        b.put("fmt ".toByteArray()); b.putInt(16); b.putShort(1); b.putShort(1)
        b.putInt(sr); b.putInt(sr * 2); b.putShort(2); b.putShort(16)
        b.put("data".toByteArray()); b.putInt(dataLen)
        for (x in pcm) b.putShort(x)
        return b.array()
    }
}
