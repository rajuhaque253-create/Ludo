package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

class SoundManager(context: Context) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile var soundEnabled: Boolean = true
    @Volatile var vibrationEnabled: Boolean = true
    @Volatile private var musicWanted: Boolean = true
    @Volatile private var isForeground: Boolean = true

    private var musicJob: Job? = null

    private val sampleRate = 22050

    fun updateSettings(sound: Boolean, music: Boolean, vibration: Boolean) {
        soundEnabled = sound
        vibrationEnabled = vibration
        musicWanted = music
        syncMusicPlayback()
    }

    fun setAppForeground(foreground: Boolean) {
        isForeground = foreground
        syncMusicPlayback()
    }

    private fun syncMusicPlayback() {
        val shouldPlay = musicWanted && isForeground
        if (shouldPlay && musicJob?.isActive != true) {
            startMusicLoop()
        } else if (!shouldPlay) {
            musicJob?.cancel()
            musicJob = null
        }
    }

    private fun startMusicLoop() {
        musicJob?.cancel()
        musicJob = scope.launch {
            // Gentle royal pentatonic marimba loop (C5, E5, G5, A5, G5, E5, D5, G4)
            val melodyHz = doubleArrayOf(
                523.25, 659.25, 783.99, 880.0,
                783.99, 659.25, 587.33, 392.00,
                523.25, 659.25, 783.99, 1046.50,
                880.00, 783.99, 659.25, 587.33
            )
            val bassHz = doubleArrayOf(
                130.81, 0.0, 196.00, 0.0,
                174.61, 0.0, 146.83, 0.0,
                130.81, 0.0, 196.00, 0.0,
                220.00, 0.0, 196.00, 0.0
            )
            val stepSamples = (sampleRate * 0.34).toInt()
            val bufferSize = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(stepSamples * 2)

            val track = runCatching {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(bufferSize)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            }.getOrNull() ?: return@launch

            try {
                track.play()
                var step = 0
                while (isActive && musicWanted && isForeground) {
                    val mFreq = melodyHz[step % melodyHz.size]
                    val bFreq = bassHz[step % bassHz.size]
                    val pcm = ShortArray(stepSamples)
                    for (i in 0 until stepSamples) {
                        val t = i.toDouble() / sampleRate
                        val envM = exp(-t * 7.5)
                        val envB = exp(-t * 4.0)
                        var s = sin(2.0 * PI * mFreq * t) * 0.10 * envM
                        if (bFreq > 0.0) {
                            s += sin(2.0 * PI * bFreq * t) * 0.08 * envB
                        }
                        pcm[i] = (s * Short.MAX_VALUE).toInt().coerceIn(-32768, 32767).toShort()
                    }
                    track.write(pcm, 0, pcm.size)
                    step++
                }
            } catch (_: Exception) {
                // Ignore audio hardware interruption
            } finally {
                runCatching {
                    track.stop()
                    track.release()
                }
            }
        }
    }

    fun playTap() {
        if (!soundEnabled) return
        playToneSequence(listOf(660.0 to 45))
    }

    fun playDiceRoll() {
        if (vibrationEnabled) vibrate(25)
        if (!soundEnabled) return
        scope.launch {
            val clicks = listOf(280.0, 360.0, 310.0, 440.0, 390.0, 520.0)
            for (freq in clicks) {
                playPcmSamples(synthesizeNote(freq, 36, amplitude = 0.25, decay = 18.0))
                delay(42)
            }
        }
    }

    fun playTokenHop() {
        if (!soundEnabled) return
        playToneSequence(listOf(520.0 to 55, 680.0 to 45))
    }

    fun playSafeStar() {
        if (!soundEnabled) return
        playToneSequence(listOf(587.33 to 70, 880.0 to 110))
    }

    fun playCapture() {
        if (vibrationEnabled) vibrate(70)
        if (!soundEnabled) return
        playToneSequence(listOf(420.0 to 70, 260.0 to 90, 180.0 to 140))
    }

    fun playHomeFinish() {
        if (vibrationEnabled) vibrate(50)
        if (!soundEnabled) return
        playToneSequence(listOf(523.25 to 80, 659.25 to 80, 783.99 to 90, 1046.50 to 180))
    }

    fun playVictory() {
        if (vibrationEnabled) vibrate(120)
        if (!soundEnabled) return
        playToneSequence(
            listOf(
                523.25 to 90,
                659.25 to 90,
                783.99 to 90,
                1046.50 to 140,
                783.99 to 90,
                1046.50 to 280
            )
        )
    }

    private fun playToneSequence(notes: List<Pair<Double, Int>>) {
        scope.launch {
            for ((freq, durationMs) in notes) {
                playPcmSamples(synthesizeNote(freq, durationMs, amplitude = 0.30, decay = 9.0))
            }
        }
    }

    private fun synthesizeNote(
        freqHz: Double,
        durationMs: Int,
        amplitude: Double,
        decay: Double
    ): ShortArray {
        val count = ((sampleRate * durationMs) / 1000).coerceAtLeast(1)
        val samples = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val env = exp(-t * decay)
            val wave = sin(2.0 * PI * freqHz * t) + 0.35 * sin(4.0 * PI * freqHz * t)
            samples[i] = (wave * amplitude * env * Short.MAX_VALUE)
                .toInt()
                .coerceIn(-32768, 32767)
                .toShort()
        }
        return samples
    }

    private fun playPcmSamples(samples: ShortArray) {
        val byteCount = samples.size * 2
        val track = runCatching {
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
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(byteCount)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
        }.getOrNull() ?: return

        try {
            track.write(samples, 0, samples.size)
            track.play()
            Thread.sleep((samples.size * 1000L) / sampleRate + 15L)
        } catch (_: Exception) {
            // Ignore audio hardware interruption
        } finally {
            runCatching {
                track.stop()
                track.release()
            }
        }
    }

    private fun vibrate(ms: Long) {
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (vibrator?.hasVibrator() == true) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(ms)
                }
            }
        }
    }

    fun release() {
        musicJob?.cancel()
        scope.cancel()
    }
}
