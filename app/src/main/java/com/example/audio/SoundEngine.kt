package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

private const val SAMPLE_RATE = 22050
private const val BUFFER_FRAMES = 512

private class ActiveVoice(
    val startFreq: Double,
    val endFreq: Double,
    val durationSec: Double,
    val volume: Double,
    val waveform: Int, // 0 = sine, 1 = triangle/marimba, 2 = soft square
    var elapsedSec: Double = 0.0,
    var phase: Double = 0.0
)

/**
 * Lightweight procedural cartoon synthesizer producing both cheerful looping
 * background music and snappy low-latency arcade sound effects via AudioTrack.
 */
class SoundEngine {
    @Volatile var musicEnabled: Boolean = true
    @Volatile var sfxEnabled: Boolean = true

    private val running = AtomicBoolean(false)
    private val foreground = AtomicBoolean(true)
    private val inGameplay = AtomicBoolean(false)
    private var workerThread: Thread? = null
    private val voices = CopyOnWriteArrayList<ActiveVoice>()

    // Cheerful bouncy C-major / A-minor candy-sky melody (MIDI notes, 0 = rest)
    private val melodyNotes = intArrayOf(
        72, 76, 79, 84, 79, 76, 74, 0,
        72, 76, 79, 81, 79, 74, 72, 0,
        69, 72, 76, 81, 79, 76, 74, 0,
        71, 74, 79, 83, 84, 0, 79, 0
    )
    private val bassNotes = intArrayOf(
        48, 0, 55, 0, 48, 0, 55, 0,
        45, 0, 52, 0, 45, 0, 52, 0,
        41, 0, 48, 0, 43, 0, 50, 0,
        48, 0, 55, 0, 48, 0, 0, 0
    )

    fun start() {
        if (!running.compareAndSet(false, true)) return
        workerThread = Thread({ audioLoop() }, "ColorJumpAudio").apply {
            isDaemon = true
            priority = Thread.MAX_PRIORITY - 1
            start()
        }
    }

    fun setForeground(isForeground: Boolean) {
        foreground.set(isForeground)
    }

    fun setGameplayActive(active: Boolean) {
        inGameplay.set(active)
    }

    fun release() {
        running.set(false)
        voices.clear()
        workerThread?.interrupt()
        workerThread = null
    }

    fun playJump() {
        if (!sfxEnabled) return
        voices.add(ActiveVoice(startFreq = 320.0, endFreq = 690.0, durationSec = 0.14, volume = 0.24, waveform = 1))
    }

    fun playDoubleJump() {
        if (!sfxEnabled) return
        voices.add(ActiveVoice(startFreq = 460.0, endFreq = 980.0, durationSec = 0.17, volume = 0.26, waveform = 1))
        voices.add(ActiveVoice(startFreq = 690.0, endFreq = 1220.0, durationSec = 0.11, volume = 0.13, waveform = 0))
    }

    fun playLand() {
        if (!sfxEnabled) return
        voices.add(ActiveVoice(startFreq = 190.0, endFreq = 110.0, durationSec = 0.08, volume = 0.16, waveform = 0))
    }

    fun playCoin(combo: Int = 1) {
        if (!sfxEnabled) return
        val semitoneBoost = (combo.coerceIn(1, 8) - 1)
        val mult = Math.pow(2.0, semitoneBoost / 12.0)
        voices.add(ActiveVoice(startFreq = 880.0 * mult, endFreq = 1320.0 * mult, durationSec = 0.14, volume = 0.22, waveform = 0))
    }

    fun playUnlock() {
        if (!sfxEnabled) return
        voices.add(ActiveVoice(523.25, 523.25, 0.11, 0.22, 1))
        voices.add(ActiveVoice(659.25, 659.25, 0.18, 0.20, 1))
        voices.add(ActiveVoice(783.99, 1046.50, 0.30, 0.24, 0))
    }

    fun playButton() {
        if (!sfxEnabled) return
        voices.add(ActiveVoice(startFreq = 520.0, endFreq = 660.0, durationSec = 0.06, volume = 0.12, waveform = 0))
    }

    fun playGameOver() {
        if (!sfxEnabled) return
        voices.add(ActiveVoice(startFreq = 360.0, endFreq = 125.0, durationSec = 0.38, volume = 0.28, waveform = 2))
        voices.add(ActiveVoice(startFreq = 260.0, endFreq = 90.0, durationSec = 0.45, volume = 0.18, waveform = 0))
    }

    private fun midiToFreq(midi: Int): Double {
        return 440.0 * Math.pow(2.0, (midi - 69) / 12.0)
    }

    private fun audioLoop() {
        val minBuf = AudioTrack.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(BUFFER_FRAMES * 4)

        val track = try {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(minBuf)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
        } catch (_: Exception) {
            return
        }

        try {
            track.play()
        } catch (_: Exception) {
            track.release()
            return
        }

        val pcm = ShortArray(BUFFER_FRAMES)
        val dt = 1.0 / SAMPLE_RATE
        var stepTimer = 0.0
        var stepIndex = 0
        var melodyFreq = 0.0
        var melodyPhase = 0.0
        var melodyEnv = 0.0
        var bassFreq = 0.0
        var bassPhase = 0.0
        var bassEnv = 0.0

        try {
            while (running.get()) {
                if (!foreground.get()) {
                    Thread.sleep(40)
                    continue
                }
                val playMusic = musicEnabled
                val stepSec = if (inGameplay.get()) 0.165 else 0.22

                for (i in pcm.indices) {
                    var mix = 0.0

                    // Music sequencer
                    if (playMusic) {
                        stepTimer += dt
                        if (stepTimer >= stepSec) {
                            stepTimer -= stepSec
                            val mNote = melodyNotes[stepIndex % melodyNotes.size]
                            val bNote = bassNotes[stepIndex % bassNotes.size]
                            if (mNote > 0) {
                                melodyFreq = midiToFreq(mNote)
                                melodyEnv = 1.0
                            }
                            if (bNote > 0) {
                                bassFreq = midiToFreq(bNote)
                                bassEnv = 1.0
                            }
                            stepIndex = (stepIndex + 1) % melodyNotes.size
                        }

                        if (melodyEnv > 0.002 && melodyFreq > 0.0) {
                            melodyPhase += 2.0 * PI * melodyFreq * dt
                            val tri = (2.0 / PI) * kotlin.math.asin(sin(melodyPhase))
                            mix += (tri * 0.65 + sin(melodyPhase) * 0.35) * melodyEnv * 0.065
                            melodyEnv *= 0.99925
                        }
                        if (bassEnv > 0.002 && bassFreq > 0.0) {
                            bassPhase += 2.0 * PI * bassFreq * dt
                            mix += sin(bassPhase) * bassEnv * 0.055
                            bassEnv *= 0.99945
                        }
                    } else {
                        melodyEnv = 0.0
                        bassEnv = 0.0
                    }

                    // Active SFX voices
                    if (voices.isNotEmpty()) {
                        for (voice in voices) {
                            voice.elapsedSec += dt
                            if (voice.elapsedSec >= voice.durationSec) {
                                voices.remove(voice)
                                continue
                            }
                            val t = (voice.elapsedSec / voice.durationSec).coerceIn(0.0, 1.0)
                            val freq = voice.startFreq + (voice.endFreq - voice.startFreq) * t
                            voice.phase += 2.0 * PI * freq * dt
                            val env = exp(-4.2 * t) * (1.0 - t * 0.35)
                            val sample = when (voice.waveform) {
                                1 -> (2.0 / PI) * kotlin.math.asin(sin(voice.phase))
                                2 -> if (sin(voice.phase) >= 0.0) 0.6 else -0.6
                                else -> sin(voice.phase)
                            }
                            mix += sample * env * voice.volume
                        }
                    }

                    val clamped = mix.coerceIn(-0.92, 0.92)
                    pcm[i] = (clamped * Short.MAX_VALUE).toInt().toShort()
                }

                track.write(pcm, 0, pcm.size)
            }
        } catch (_: InterruptedException) {
            // Normal shutdown
        } catch (_: Exception) {
            // Ignore audio device errors gracefully
        } finally {
            try {
                track.stop()
                track.release()
            } catch (_: Exception) {
            }
        }
    }
}
