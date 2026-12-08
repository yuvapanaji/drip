package com.srini.drip.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.util.Log
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin

/**
 * Soft game sounds synthesized in code at startup: no audio files are bundled or downloaded.
 * Each sound is a short PCM buffer played through a small pool of static AudioTracks.
 */
class SoundFx {

    @Volatile var enabled: Boolean = true

    private enum class Kind { DRIP, POP, PASS, GREAT, MISS }

    private val pools = HashMap<Kind, List<AudioTrack>>()
    private val nextIndex = HashMap<Kind, Int>()
    private var dripVariant = 0
    private val dripPools = ArrayList<List<AudioTrack>>()
    private val worker = Executors.newSingleThreadExecutor()

    init {
        worker.execute {
            runCatching {
                listOf(520.0, 600.0, 680.0, 760.0).forEach { f -> dripPools += pool(synthDrip(f), 2) }
                pools[Kind.POP] = pool(synthPop(), 2)
                pools[Kind.PASS] = pool(synthChime(listOf(784.0, 1046.5, 1318.5)), 1)
                pools[Kind.GREAT] = pool(synthChime(listOf(784.0, 1046.5, 1318.5, 1568.0, 2093.0)), 1)
                pools[Kind.MISS] = pool(synthMiss(), 1)
            }.onFailure { Log.w("Drip", "Sound unavailable", it) }
        }
    }

    /** A drop landing: a watery "plink" with a little pitch variety. */
    fun drip() {
        if (!enabled) return
        worker.execute {
            if (dripPools.isEmpty()) return@execute
            dripVariant = (dripVariant + 1 + (0..1).random()) % dripPools.size
            playNow(dripPools[dripVariant], Kind.DRIP)
        }
    }

    fun pop() = play(Kind.POP)
    fun pass() = play(Kind.PASS)
    fun great() = play(Kind.GREAT)
    fun miss() = play(Kind.MISS)

    private fun play(kind: Kind) {
        if (!enabled) return
        worker.execute { pools[kind]?.let { playNow(it, kind) } }
    }

    /** Runs on the worker thread only (all state here is single-threaded). */
    private fun playNow(pool: List<AudioTrack>, kind: Kind) {
        runCatching {
            val i = (nextIndex[kind] ?: 0) % pool.size
            nextIndex[kind] = i + 1
            val t = pool[i]
            if (t.playState == AudioTrack.PLAYSTATE_PLAYING) t.stop()
            t.reloadStaticData()
            t.play()
        }
    }

    // ---- Synthesis -------------------------------------------------------------------------

    private fun pool(samples: ShortArray, size: Int): List<AudioTrack> = List(size) { track(samples) }

    private fun track(samples: ShortArray): AudioTrack {
        val t = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build(),
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(RATE)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build(),
            )
            .setTransferMode(AudioTrack.MODE_STATIC)
            .setBufferSizeInBytes(samples.size * 2)
            .build()
        t.write(samples, 0, samples.size)
        return t
    }

    private fun render(seconds: Double, volume: Double, fn: (t: Double) -> Double): ShortArray {
        val n = (seconds * RATE).toInt()
        return ShortArray(n) { i ->
            val t = i.toDouble() / RATE
            val fadeIn = min(1.0, t / 0.003)          // avoid clicks
            val fadeOut = min(1.0, (seconds - t) / 0.01)
            (fn(t) * volume * fadeIn * fadeOut * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
    }

    /** Water drop: a sine whose pitch glides upward quickly, decaying fast. */
    private fun synthDrip(base: Double): ShortArray {
        var phase = 0.0
        return render(0.18, 0.45) { t ->
            val f = base + (base * 1.3) * (1 - exp(-t / 0.025))
            phase += 2 * PI * f / RATE
            sin(phase) * exp(-t / 0.045) + 0.25 * sin(phase * 2) * exp(-t / 0.02)
        }
    }

    private fun synthPop(): ShortArray {
        var phase = 0.0
        return render(0.07, 0.3) { t ->
            val f = 900.0 - 400.0 * (t / 0.07)
            phase += 2 * PI * f / RATE
            sin(phase) * exp(-t / 0.018)
        }
    }

    /** Gentle bell arpeggio for a passed round. */
    private fun synthChime(notes: List<Double>): ShortArray {
        val step = 0.085
        val length = step * notes.size + 0.5
        return render(length, 0.28) { t ->
            var s = 0.0
            notes.forEachIndexed { i, f ->
                val start = i * step
                if (t >= start) {
                    val local = t - start
                    val env = exp(-local / 0.22)
                    s += (sin(2 * PI * f * local) + 0.3 * sin(2 * PI * f * 2 * local) * exp(-local / 0.08)) * env
                }
            }
            s / 1.6
        }
    }

    /** Soft descending "womp" for a miss: never harsh. */
    private fun synthMiss(): ShortArray {
        var phase = 0.0
        return render(0.38, 0.35) { t ->
            val f = 330.0 - 120.0 * (t / 0.38)
            phase += 2 * PI * f / RATE
            (sin(phase) + 0.2 * sin(phase * 2)) * exp(-t / 0.16)
        }
    }

    private companion object {
        const val RATE = 44_100
    }
}
