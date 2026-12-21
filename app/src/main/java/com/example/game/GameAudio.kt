package com.example.game

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Pure procedural PCM synthesizer for both SFX and a looping ambient Synthwave soundtrack.
 * Separate mute toggles for Sound Effects and Background Music.
 */
class GameAudio(
    initialSfxMuted: Boolean = false,
    initialMusicMuted: Boolean = false
) {
    private val sampleRate = 22050
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Volatile
    var isSfxMuted: Boolean = initialSfxMuted

    @Volatile
    var isMusicMuted: Boolean = initialMusicMuted
        set(value) {
            field = value
            if (value) stopMusicLoop() else if (unlocked && appForeground) startMusicLoop()
        }

    @Volatile
    private var unlocked: Boolean = false

    @Volatile
    private var appForeground: Boolean = true

    private var musicJob: Job? = null

    private val jumpSamples by lazy { synthJump() }
    private val doubleJumpSamples by lazy { synthDoubleJump() }
    private val dashSamples by lazy { synthDash() }
    private val springSamples by lazy { synthSpring() }
    private val crumbleSamples by lazy { synthCrumble() }
    private val coinSamples by lazy { synthCoin() }
    private val stompSamples by lazy { synthStomp() }
    private val bossHitSamples by lazy { synthBossHit() }
    private val bossDefeatSamples by lazy { synthBossDefeat() }
    private val checkpointSamples by lazy { synthCheckpoint() }
    private val deathSamples by lazy { synthDeath() }
    private val levelClearSamples by lazy { synthLevelClear() }
    private val clickSamples by lazy { synthClick() }

    // Pre-synthesized seamless 4-bar minor synthwave loop (~6.4 seconds at 150 BPM / 8th pulse)
    private val musicLoopSamples by lazy { synthSynthwaveLoop() }

    fun unlock() {
        if (!unlocked) {
            unlocked = true
            if (!isMusicMuted && appForeground) startMusicLoop()
        }
    }

    fun onAppPause() {
        appForeground = false
        stopMusicLoop()
    }

    fun onAppResume() {
        appForeground = true
        if (unlocked && !isMusicMuted) startMusicLoop()
    }

    private fun startMusicLoop() {
        if (musicJob?.isActive == true) return
        musicJob = scope.launch {
            var track: AudioTrack? = null
            try {
                val loop = musicLoopSamples
                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
                val format = AudioFormat.Builder()
                    .setSampleRate(sampleRate)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
                track = AudioTrack.Builder()
                    .setAudioAttributes(attrs)
                    .setAudioFormat(format)
                    .setBufferSizeInBytes(loop.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(loop, 0, loop.size)
                track.setLoopPoints(0, loop.size, -1)
                track.setVolume(0.24f)
                track.play()

                while (isActive && !isMusicMuted && appForeground) {
                    delay(200L)
                }
            } catch (_: Throwable) {
                // Gracefully ignore audio limits on headless/emulated environments
            } finally {
                try {
                    track?.stop()
                    track?.release()
                } catch (_: Throwable) {
                }
            }
        }
    }

    private fun stopMusicLoop() {
        musicJob?.cancel()
        musicJob = null
    }

    fun playJump() = playSfx(jumpSamples, 0.34f)
    fun playDoubleJump() = playSfx(doubleJumpSamples, 0.36f)
    fun playDash() = playSfx(dashSamples, 0.42f)
    fun playSpring() = playSfx(springSamples, 0.42f)
    fun playCrumble() = playSfx(crumbleSamples, 0.32f)
    fun playCoin() = playSfx(coinSamples, 0.38f)
    fun playStomp() = playSfx(stompSamples, 0.44f)
    fun playBossHit() = playSfx(bossHitSamples, 0.48f)
    fun playBossDefeat() = playSfx(bossDefeatSamples, 0.56f)
    fun playCheckpoint() = playSfx(checkpointSamples, 0.42f)
    fun playDeath() = playSfx(deathSamples, 0.48f)
    fun playLevelClear() = playSfx(levelClearSamples, 0.50f)
    fun playClick() = playSfx(clickSamples, 0.24f)

    private fun playSfx(samples: ShortArray, volume: Float) {
        if (isSfxMuted || !unlocked) return
        scope.launch {
            try {
                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                val format = AudioFormat.Builder()
                    .setSampleRate(sampleRate)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
                val track = AudioTrack.Builder()
                    .setAudioAttributes(attrs)
                    .setAudioFormat(format)
                    .setBufferSizeInBytes(samples.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(samples, 0, samples.size)
                track.setVolume(volume)
                track.play()
                delay((samples.size * 1000L / sampleRate) + 40L)
                track.stop()
                track.release()
            } catch (_: Throwable) {
            }
        }
    }

    private fun synthSynthwaveLoop(): ShortArray {
        // 4 chords in A minor (Am -> F -> C -> G), 1.6s each = 6.4s seamless loop
        val durationSec = 6.4f
        val total = (sampleRate * durationSec).toInt()
        val out = ShortArray(total)

        val bassRoots = floatArrayOf(110f, 87.31f, 130.81f, 98f)
        val arps = arrayOf(
            floatArrayOf(220f, 261.63f, 329.63f, 440f),
            floatArrayOf(174.61f, 220f, 261.63f, 349.23f),
            floatArrayOf(261.63f, 329.63f, 392f, 523.25f),
            floatArrayOf(196f, 246.94f, 293.66f, 392f)
        )
        val chordLen = 1.6f
        val stepLen = 0.2f // 8 steps per chord

        var bassPhase = 0.0
        var arpPhase = 0.0
        var padPhase = 0.0

        for (i in 0 until total) {
            val t = i.toFloat() / sampleRate
            val chordIdx = ((t / chordLen).toInt()).coerceIn(0, 3)
            val localChordT = t - chordIdx * chordLen
            val stepIdx = ((localChordT / stepLen).toInt()).coerceIn(0, 7)
            val localStepT = localChordT - stepIdx * stepLen

            // Driving pulsing synthwave bass (8th notes)
            val bFreq = bassRoots[chordIdx]
            bassPhase += 2.0 * PI * bFreq / sampleRate
            val bEnv = exp(-localStepT * 6.5f) * 0.42f
            val bSaw = ((bassPhase / (2.0 * PI)) % 1.0 * 2.0 - 1.0).toFloat()
            val bass = (bSaw * 0.45f + sin(bassPhase).toFloat() * 0.55f) * bEnv

            // Sparkling neon arpeggio
            val aFreq = arps[chordIdx][stepIdx % 4]
            arpPhase += 2.0 * PI * aFreq / sampleRate
            val aEnv = exp(-localStepT * 9.5f) * 0.24f
            val arp = (sin(arpPhase) * 0.78 + sin(arpPhase * 2.0) * 0.22).toFloat() * aEnv

            // Soft warm pad
            padPhase += 2.0 * PI * (bFreq * 2f) / sampleRate
            val padEnv = 0.12f * (0.7f + 0.3f * sin(2.0 * PI * 0.5 * t).toFloat())
            val pad = sin(padPhase).toFloat() * padEnv

            // Subtle soft kick pulse every 0.4s
            val beatT = t % 0.4f
            val kick = if (beatT < 0.11f) {
                val kFreq = 135f * exp(-beatT * 26f) + 42f
                sin(2.0 * PI * kFreq * beatT).toFloat() * exp(-beatT * 22f) * 0.34f
            } else 0f

            val sample = (bass + arp + pad + kick).coerceIn(-0.95f, 0.95f)
            out[i] = (sample * Short.MAX_VALUE * 0.75f).toInt().toShort()
        }
        return out
    }

    private fun synthJump(): ShortArray {
        val len = (sampleRate * 0.13f).toInt()
        val out = ShortArray(len)
        var phase = 0.0
        for (i in 0 until len) {
            val t = i.toFloat() / sampleRate
            phase += 2.0 * PI * (260f + t * 2400f) / sampleRate
            val env = exp(-t * 18f)
            out[i] = ((sin(phase) * 0.78 + sin(phase * 2.0) * 0.22).toFloat() * env * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthDoubleJump(): ShortArray {
        val len = (sampleRate * 0.16f).toInt()
        val out = ShortArray(len)
        var phase = 0.0
        for (i in 0 until len) {
            val t = i.toFloat() / sampleRate
            phase += 2.0 * PI * (420f + t * 3100f) / sampleRate
            val env = exp(-t * 15f)
            out[i] = ((sin(phase) * 0.7 + sin(phase * 1.5) * 0.3).toFloat() * env * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthDash(): ShortArray {
        val len = (sampleRate * 0.18f).toInt()
        val out = ShortArray(len)
        var phase = 0.0
        val rng = kotlin.random.Random(7)
        for (i in 0 until len) {
            val t = i.toFloat() / sampleRate
            phase += 2.0 * PI * (680f * exp(-t * 9f) + 180f) / sampleRate
            val env = exp(-t * 13f)
            val noise = (rng.nextFloat() * 2f - 1f) * 0.42f
            out[i] = ((sin(phase).toFloat() * 0.58f + noise) * env * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthSpring(): ShortArray {
        val len = (sampleRate * 0.22f).toInt()
        val out = ShortArray(len)
        var phase = 0.0
        for (i in 0 until len) {
            val t = i.toFloat() / sampleRate
            val freq = 240f + t * 2800f + sin(t * 75f) * 45f
            phase += 2.0 * PI * freq / sampleRate
            val env = exp(-t * 9.5f)
            out[i] = (sin(phase).toFloat() * env * Short.MAX_VALUE * 0.9f).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthCrumble(): ShortArray {
        val len = (sampleRate * 0.14f).toInt()
        val out = ShortArray(len)
        val rng = kotlin.random.Random(31)
        for (i in 0 until len) {
            val t = i.toFloat() / sampleRate
            val env = exp(-t * 18f)
            val noise = (rng.nextFloat() * 2f - 1f) * 0.7f
            val low = sin(2.0 * PI * 110.0 * t).toFloat() * 0.3f
            out[i] = ((noise + low) * env * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthCoin(): ShortArray {
        val len = (sampleRate * 0.18f).toInt()
        val out = ShortArray(len)
        var phase = 0.0
        for (i in 0 until len) {
            val t = i.toFloat() / sampleRate
            phase += 2.0 * PI * (if (t < 0.065f) 987.77f else 1318.51f) / sampleRate
            val env = exp(-t * 14f)
            out[i] = (sin(phase).toFloat() * env * Short.MAX_VALUE * 0.9f).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthStomp(): ShortArray {
        val len = (sampleRate * 0.12f).toInt()
        val out = ShortArray(len)
        var phase = 0.0
        for (i in 0 until len) {
            val t = i.toFloat() / sampleRate
            phase += 2.0 * PI * (310f * exp(-t * 16f) + 95f) / sampleRate
            val env = exp(-t * 22f)
            val sq = if (sin(phase) >= 0.0) 0.72f else -0.72f
            out[i] = ((sq * 0.45f + sin(phase).toFloat() * 0.55f) * env * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthBossHit(): ShortArray {
        val len = (sampleRate * 0.22f).toInt()
        val out = ShortArray(len)
        var phase = 0.0
        for (i in 0 until len) {
            val t = i.toFloat() / sampleRate
            phase += 2.0 * PI * (240f * exp(-t * 8f) + 70f) / sampleRate
            val env = exp(-t * 12f)
            out[i] = (sin(phase).toFloat() * env * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthBossDefeat(): ShortArray {
        val notes = floatArrayOf(220f, 329.63f, 440f, 523.25f, 659.25f, 880f)
        val noteLen = (sampleRate * 0.085f).toInt()
        val out = ShortArray(noteLen * notes.size + (sampleRate * 0.28f).toInt())
        var phase = 0.0
        for (i in out.indices) {
            val idx = (i / noteLen).coerceAtMost(notes.lastIndex)
            val lt = (i - idx * noteLen).coerceAtLeast(0).toFloat() / sampleRate
            phase += 2.0 * PI * notes[idx] / sampleRate
            val env = exp(-lt * if (idx == notes.lastIndex) 4.5f else 9f)
            out[i] = (sin(phase).toFloat() * env * Short.MAX_VALUE * 0.9f).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthCheckpoint(): ShortArray {
        val notes = floatArrayOf(523.25f, 783.99f, 1046.5f)
        val noteLen = (sampleRate * 0.075f).toInt()
        val out = ShortArray(noteLen * notes.size + (sampleRate * 0.1f).toInt())
        var phase = 0.0
        for (i in out.indices) {
            val idx = (i / noteLen).coerceAtMost(notes.lastIndex)
            val lt = (i - idx * noteLen).coerceAtLeast(0).toFloat() / sampleRate
            phase += 2.0 * PI * notes[idx] / sampleRate
            val env = exp(-lt * 11f)
            out[i] = (sin(phase).toFloat() * env * Short.MAX_VALUE * 0.85f).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthDeath(): ShortArray {
        val len = (sampleRate * 0.34f).toInt()
        val out = ShortArray(len)
        var phase = 0.0
        for (i in 0 until len) {
            val t = i.toFloat() / sampleRate
            phase += 2.0 * PI * (320f * exp(-t * 5.8f) + 55f) / sampleRate
            val env = exp(-t * 7.2f)
            val saw = ((phase / (2.0 * PI)) % 1.0 * 2.0 - 1.0).toFloat()
            out[i] = ((saw * 0.55f + sin(phase).toFloat() * 0.45f) * env * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthLevelClear(): ShortArray {
        val notes = floatArrayOf(523.25f, 659.25f, 783.99f, 1046.5f, 1318.51f)
        val noteLen = (sampleRate * 0.09f).toInt()
        val out = ShortArray(noteLen * notes.size + (sampleRate * 0.24f).toInt())
        var phase = 0.0
        for (i in out.indices) {
            val idx = (i / noteLen).coerceAtMost(notes.lastIndex)
            val lt = (i - idx * noteLen).coerceAtLeast(0).toFloat() / sampleRate
            phase += 2.0 * PI * notes[idx] / sampleRate
            val env = exp(-lt * if (idx == notes.lastIndex) 5.5f else 9.5f)
            out[i] = ((sin(phase) * 0.72 + sin(phase * 1.5) * 0.18 + sin(phase * 2.0) * 0.14).toFloat() * env * Short.MAX_VALUE * 0.9f).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthClick(): ShortArray {
        val len = (sampleRate * 0.032f).toInt()
        val out = ShortArray(len)
        for (i in 0 until len) {
            val t = i.toFloat() / sampleRate
            val env = exp(-t * 90f)
            out[i] = (sin(2.0 * PI * 860.0 * t).toFloat() * env * Short.MAX_VALUE * 0.7f).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }
}
