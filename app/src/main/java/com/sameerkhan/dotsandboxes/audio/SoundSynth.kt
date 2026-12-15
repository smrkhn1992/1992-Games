package com.sameerkhan.dotsandboxes.audio

import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.tanh

enum class Sfx { LINE, BOX, WIN }

/**
 * Synthesises the game's sound effects as 16-bit mono WAV data, so the APK needs no
 * audio assets. Soft sine "bells" with exponential decay keep the sounds pleasant.
 */
object SoundSynth {

    private const val RATE = 44_100

    fun render(sfx: Sfx): ByteArray = toWav(
        when (sfx) {
            Sfx.LINE -> buffer(0.18f).also {
                addTone(it, 0f, 640f, 520f, decay = 0.045f, amp = 0.42f, harmonics = floatArrayOf(1f, 0.28f))
            }
            Sfx.BOX -> buffer(0.8f).also {
                addTone(it, 0f, 783.99f, decay = 0.18f, amp = 0.26f, harmonics = floatArrayOf(1f, 0.4f, 0.14f))
                addTone(it, 0.075f, 1174.66f, decay = 0.26f, amp = 0.24f, harmonics = floatArrayOf(1f, 0.32f, 0.1f))
            }
            Sfx.WIN -> buffer(1.7f).also {
                val notes = floatArrayOf(523.25f, 659.25f, 783.99f, 1046.5f)
                notes.forEachIndexed { i, f ->
                    addTone(
                        it, i * 0.11f, f,
                        decay = if (i == notes.lastIndex) 0.6f else 0.24f,
                        amp = 0.21f,
                        harmonics = floatArrayOf(1f, 0.35f, 0.12f),
                    )
                }
            }
        },
    )

    private fun buffer(seconds: Float) = FloatArray((seconds * RATE).toInt())

    private fun addTone(
        buf: FloatArray,
        startSec: Float,
        freq: Float,
        endFreq: Float = freq,
        decay: Float,
        amp: Float,
        harmonics: FloatArray,
        attack: Float = 0.004f,
        glide: Float = 0.12f,
    ) {
        val start = (startSec * RATE).toInt()
        var phase = 0.0
        for (i in start until buf.size) {
            val t = (i - start).toFloat() / RATE
            val f = freq + (endFreq - freq) * min(1f, t / glide)
            phase += 2.0 * PI * f / RATE
            val env = (if (t < attack) t / attack else 1f) * exp(-t / decay)
            if (t > attack && env < 0.0004f) break
            var s = 0.0
            harmonics.forEachIndexed { h, a -> s += a * sin(phase * (h + 1)) }
            buf[i] += (amp * env * s).toFloat()
        }
    }

    private fun toWav(buf: FloatArray): ByteArray {
        // Short fade-out to avoid a click at the end.
        val fade = min(buf.size, RATE / 200)
        for (i in 0 until fade) buf[buf.size - 1 - i] *= i.toFloat() / fade

        val dataBytes = buf.size * 2
        val out = ByteBuffer.allocate(44 + dataBytes).order(ByteOrder.LITTLE_ENDIAN)
        out.put("RIFF".toByteArray(Charsets.US_ASCII))
        out.putInt(36 + dataBytes)
        out.put("WAVE".toByteArray(Charsets.US_ASCII))
        out.put("fmt ".toByteArray(Charsets.US_ASCII))
        out.putInt(16)
        out.putShort(1) // PCM
        out.putShort(1) // mono
        out.putInt(RATE)
        out.putInt(RATE * 2)
        out.putShort(2)
        out.putShort(16)
        out.put("data".toByteArray(Charsets.US_ASCII))
        out.putInt(dataBytes)
        for (s in buf) out.putShort((tanh(s.toDouble()) * 32767 * 0.92).toInt().toShort())
        return out.array()
    }
}
