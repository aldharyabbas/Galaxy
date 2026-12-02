package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

enum class SoundEvent {
    LASER,
    HIT,
    EXPLOSION,
    BOSS_EXPLOSION,
    COIN,
    POWERUP,
    PLAYER_HIT,
    UPGRADE,
    WAVE_START
}

class SoundEffectsManager(context: Context) {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private var soundPool: SoundPool? = null
    private val soundIds = mutableMapOf<SoundEvent, Int>()
    private val lastPlayMillis = mutableMapOf<SoundEvent, Long>()

    @Volatile
    private var sfxEnabled: Boolean = true

    @Volatile
    private var sfxVolume: Float = 0.85f

    @Volatile
    private var isInitialized: Boolean = false

    init {
        initializeAsync()
    }

    fun updateSettings(enabled: Boolean, volume: Float) {
        sfxEnabled = enabled
        sfxVolume = volume.coerceIn(0f, 1f)
    }

    private fun initializeAsync() {
        scope.launch {
            try {
                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                val pool = SoundPool.Builder()
                    .setMaxStreams(10)
                    .setAudioAttributes(attrs)
                    .build()
                soundPool = pool

                val sampleRate = 22050
                val generators: Map<SoundEvent, () -> ShortArray> = mapOf(
                    SoundEvent.LASER to { synthLaser(sampleRate) },
                    SoundEvent.HIT to { synthHit(sampleRate) },
                    SoundEvent.EXPLOSION to { synthExplosion(sampleRate, durationMs = 240, deep = false) },
                    SoundEvent.BOSS_EXPLOSION to { synthExplosion(sampleRate, durationMs = 520, deep = true) },
                    SoundEvent.COIN to { synthCoin(sampleRate) },
                    SoundEvent.POWERUP to { synthArpeggio(sampleRate, floatArrayOf(523.25f, 659.25f, 783.99f, 1046.5f)) },
                    SoundEvent.PLAYER_HIT to { synthPlayerHit(sampleRate) },
                    SoundEvent.UPGRADE to { synthArpeggio(sampleRate, floatArrayOf(440f, 554.37f, 659.25f, 880f)) },
                    SoundEvent.WAVE_START to { synthWaveSweep(sampleRate) }
                )

                generators.forEach { (event, gen) ->
                    val wavFile = File(appContext.cacheDir, "sfx_${event.name.lowercase()}.wav")
                    writeWav(wavFile, sampleRate, gen())
                    val id = pool.load(wavFile.absolutePath, 1)
                    soundIds[event] = id
                }
                isInitialized = true
            } catch (_: Throwable) {
                isInitialized = false
            }
        }
    }

    fun play(event: SoundEvent) {
        if (!sfxEnabled || !isInitialized || sfxVolume <= 0.01f) return
        val pool = soundPool ?: return
        val id = soundIds[event] ?: return

        val now = System.currentTimeMillis()
        val minIntervalMs = when (event) {
            SoundEvent.LASER -> 65L
            SoundEvent.HIT -> 45L
            SoundEvent.COIN -> 35L
            else -> 0L
        }
        val prev = lastPlayMillis[event] ?: 0L
        if (now - prev < minIntervalMs) return
        lastPlayMillis[event] = now

        val gain = when (event) {
            SoundEvent.LASER -> sfxVolume * 0.42f
            SoundEvent.HIT -> sfxVolume * 0.35f
            SoundEvent.COIN -> sfxVolume * 0.65f
            else -> sfxVolume * 0.85f
        }.coerceIn(0f, 1f)

        try {
            pool.play(id, gain, gain, 1, 0, 1.0f)
        } catch (_: Throwable) {
        }
    }

    fun release() {
        try {
            soundPool?.release()
            soundPool = null
            soundIds.clear()
            isInitialized = false
        } catch (_: Throwable) {
        }
    }

    private fun synthLaser(sr: Int): ShortArray {
        val count = (sr * 0.075f).toInt()
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toFloat() / count
            val freq = 960.0 - 690.0 * t
            phase += 2.0 * PI * freq / sr
            val env = exp(-t * 4.5f)
            val sample = (sin(phase) * 0.65 + sin(phase * 2.0) * 0.2) * env
            out[i] = (sample * 18000).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthHit(sr: Int): ShortArray {
        val count = (sr * 0.042f).toInt()
        val out = ShortArray(count)
        var phase = 0.0
        val rng = Random(7)
        for (i in 0 until count) {
            val t = i.toFloat() / count
            val freq = 320.0 - 190.0 * t
            phase += 2.0 * PI * freq / sr
            val env = exp(-t * 7f)
            val sample = (sin(phase) * 0.7 + (rng.nextFloat() * 2f - 1f) * 0.3) * env
            out[i] = (sample * 16000).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthExplosion(sr: Int, durationMs: Int, deep: Boolean): ShortArray {
        val count = (sr * durationMs / 1000f).toInt()
        val out = ShortArray(count)
        val rng = Random(if (deep) 42 else 19)
        var lowPass = 0.0
        var subPhase = 0.0
        for (i in 0 until count) {
            val t = i.toFloat() / count
            val noise = rng.nextDouble() * 2.0 - 1.0
            val cutoff = if (deep) 0.14 else 0.24
            lowPass = lowPass * (1.0 - cutoff) + noise * cutoff
            val subFreq = if (deep) (110.0 - 75.0 * t) else (150.0 - 105.0 * t)
            subPhase += 2.0 * PI * subFreq / sr
            val env = exp(-t * if (deep) 3.4f else 5.2f)
            val sample = (lowPass * 0.75 + sin(subPhase) * 0.55) * env
            out[i] = (sample * 24000).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthCoin(sr: Int): ShortArray {
        val count = (sr * 0.13f).toInt()
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toFloat() / count
            val freq = if (t < 0.35f) 987.77 else 1318.51
            phase += 2.0 * PI * freq / sr
            val env = exp(-t * 4.2f)
            val sample = (sin(phase) * 0.8 + sin(phase * 2.0) * 0.2) * env
            out[i] = (sample * 19000).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthArpeggio(sr: Int, notes: FloatArray): ShortArray {
        val count = (sr * 0.24f).toInt()
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toFloat() / count
            val noteIdx = (t * notes.size).toInt().coerceIn(0, notes.lastIndex)
            val freq = notes[noteIdx].toDouble()
            phase += 2.0 * PI * freq / sr
            val env = (1f - t * 0.65f) * (if (t < 0.04f) t / 0.04f else 1f)
            val sample = (sin(phase) * 0.75 + sin(phase * 1.5) * 0.2) * env
            out[i] = (sample * 19000).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthPlayerHit(sr: Int): ShortArray {
        val count = (sr * 0.22f).toInt()
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toFloat() / count
            val freq = 220.0 - 135.0 * t
            phase += 2.0 * PI * freq / sr
            val saw = ((phase / (2.0 * PI)) % 1.0) * 2.0 - 1.0
            val env = exp(-t * 4.5f)
            val sample = (saw * 0.55 + sin(phase) * 0.45) * env
            out[i] = (sample * 21000).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthWaveSweep(sr: Int): ShortArray {
        val count = (sr * 0.21f).toInt()
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toFloat() / count
            val freq = 310.0 + 360.0 * t
            phase += 2.0 * PI * freq / sr
            val env = sin(t * PI)
            val sample = (sin(phase) * 0.7 + sin(phase * 0.5) * 0.3) * env
            out[i] = (sample * 18000).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun writeWav(file: File, sampleRate: Int, samples: ShortArray) {
        val dataSize = samples.size * 2
        val buffer = ByteBuffer.allocate(44 + dataSize).order(ByteOrder.LITTLE_ENDIAN)
        buffer.put("RIFF".toByteArray(Charsets.US_ASCII))
        buffer.putInt(36 + dataSize)
        buffer.put("WAVE".toByteArray(Charsets.US_ASCII))
        buffer.put("fmt ".toByteArray(Charsets.US_ASCII))
        buffer.putInt(16)
        buffer.putShort(1)
        buffer.putShort(1)
        buffer.putInt(sampleRate)
        buffer.putInt(sampleRate * 2)
        buffer.putShort(2)
        buffer.putShort(16)
        buffer.put("data".toByteArray(Charsets.US_ASCII))
        buffer.putInt(dataSize)
        for (s in samples) {
            buffer.putShort(s)
        }
        FileOutputStream(file).use { it.write(buffer.array()) }
    }
}
