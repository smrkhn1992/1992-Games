package com.sameerkhan.dotsandboxes.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import kotlin.concurrent.thread

/** Sound effects and vibration, each individually switchable from settings. */
class FeedbackManager(context: Context) : GameFeedback {

    private val appContext = context.applicationContext

    @Volatile override var soundEnabled = true
    @Volatile override var vibrationEnabled = true

    private val soundPool: SoundPool = SoundPool.Builder()
        .setMaxStreams(6)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build(),
        )
        .build()

    private val soundIds = ConcurrentHashMap<Sfx, Int>()
    private val loadedIds: MutableSet<Int> = ConcurrentHashMap.newKeySet()

    private val vibrator: Vibrator? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            appContext.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }

    init {
        soundPool.setOnLoadCompleteListener { _, id, status -> if (status == 0) loadedIds.add(id) }
        thread(name = "sfx-loader", isDaemon = true) {
            Sfx.entries.forEach { sfx ->
                runCatching {
                    val file = File(appContext.cacheDir, "sfx_${sfx.name.lowercase()}_v1.wav")
                    if (!file.exists() || file.length() == 0L) file.writeBytes(SoundSynth.render(sfx))
                    soundIds[sfx] = soundPool.load(file.path, 1)
                }
            }
        }
    }

    /** Each seat's lines play at a slightly different pitch so players sound different. */
    override fun lineDrawn(player: Int) {
        play(Sfx.LINE, rate = LINE_PITCH[player.coerceIn(0, LINE_PITCH.lastIndex)])
        vibrate(longArrayOf(0, 14), intArrayOf(0, 90))
    }

    override fun boxCompleted() {
        play(Sfx.BOX)
        vibrate(longArrayOf(0, 22, 50, 30), intArrayOf(0, 200, 0, 150))
    }

    override fun victory() {
        play(Sfx.WIN)
        vibrate(longArrayOf(0, 40, 70, 40, 70, 90), intArrayOf(0, 180, 0, 200, 0, 255))
    }

    private companion object {
        val LINE_PITCH = floatArrayOf(1.0f, 0.84f, 1.12f, 0.94f)
    }

    private fun play(sfx: Sfx, rate: Float = 1f) {
        if (!soundEnabled) return
        val id = soundIds[sfx] ?: return
        if (id !in loadedIds) return
        soundPool.play(id, 0.9f, 0.9f, 1, 0, rate)
    }

    private fun vibrate(timings: LongArray, amplitudes: IntArray) {
        if (!vibrationEnabled) return
        val v = vibrator ?: return
        runCatching {
            if (!v.hasVibrator()) return
            val effect = if (v.hasAmplitudeControl()) {
                VibrationEffect.createWaveform(timings, amplitudes, -1)
            } else {
                VibrationEffect.createWaveform(timings, -1)
            }
            v.vibrate(effect)
        }
    }

    override fun release() {
        soundPool.release()
    }
}
