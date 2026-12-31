package com.nuvio.tv.ui.screens.player

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import com.nuvio.tv.data.local.SpatialAudioMode
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max

/**
 * Lightweight stereo-speaker crosstalk cancellation (LCC — Localization Cue Correction),
 * ported from MeteorStudioASU/lcc (MIT / public domain):
 *   Copyright (c) 2024 L&L Innovation Labs
 *   Authors: Robert LiKamWa (@roblkw_asu) & Matthew Lane (@mattlane66)
 *
 * Tuned for coaxial near-field studio monitors (e.g. JBL 104 - BT):
 * - Bass below 180 Hz is kept mono and bypasses XTC so small woofers retain punch and headroom.
 * - Cross-delayed negative feedback cancels speaker crosstalk in a narrow TV-room triangle
 *   using a fixed fractional-sample ring buffer (zero lookahead, lip-sync safe).
 * - Presets are unity-normalized for steady mono dialogue (L = R) so toggling Off / Subtle / Wide
 *   avoids sudden loudness jumps.
 * - Reuses [PeakLimiter] (-1 dBFS ceiling) to prevent clipping on loud stereo transients.
 */
internal class SpatialAudioProcessor : BaseAudioProcessor() {

    private class Preset(
        val inputGain: Float,
        val decayGain: Float,
        val centerBlend: Float,
        val delayUs: Float
    ) {
        // Normalize endGain so steady mono (L = R) stays at unity (0 dB):
        //   raw = inputGain / (1 + decayGain), mid = inputGain * centerBlend
        val endGain: Float = 1f / (inputGain * (1f / (1f + decayGain) + centerBlend))
    }

    @Volatile
    private var mode: SpatialAudioMode = SpatialAudioMode.OFF

    private var configuredSampleRate = 0
    private var delayInt = 1
    private var delayFrac = 0.5f
    private var configuredDelayUs = 0f
    private var bassAlpha = 0f

    // 1-pole low-pass state for mono bass split
    private var lpL = 0f
    private var lpR = 0f

    // Circular buffer for LCC feedback outputs (power of 2, supports up to 384 kHz)
    private val ringL = FloatArray(RING_SIZE)
    private val ringR = FloatArray(RING_SIZE)
    private var writePos = 0

    private val limiter = PeakLimiter(ceiling = 0.891f, holdMs = 10f, releaseMs = 100f)

    fun setMode(mode: SpatialAudioMode) {
        this.mode = mode
    }

    fun currentMode(): SpatialAudioMode = mode

    fun isSpatialAudioEnabled(): Boolean = mode != SpatialAudioMode.OFF

    override fun isActive(): Boolean {
        return super.isActive() && isSpatialAudioEnabled()
    }

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        // Apply strictly to stereo PCM (Bluetooth A2DP & stereo downmix always arrive as 2 ch).
        if (inputAudioFormat.channelCount != 2) {
            return AudioProcessor.AudioFormat.NOT_SET
        }
        return when (inputAudioFormat.encoding) {
            C.ENCODING_PCM_16BIT,
            C.ENCODING_PCM_FLOAT -> inputAudioFormat
            else -> AudioProcessor.AudioFormat.NOT_SET
        }
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        if (!inputBuffer.hasRemaining()) return

        val outputBuffer = replaceOutputBuffer(inputBuffer.remaining())
        val preset = presetFor(mode)
        if (preset == null || inputAudioFormat.channelCount != 2) {
            outputBuffer.put(inputBuffer)
            outputBuffer.flip()
            return
        }

        configureFor(inputAudioFormat.sampleRate, preset.delayUs)

        inputBuffer.order(ByteOrder.nativeOrder())
        outputBuffer.order(ByteOrder.nativeOrder())
        val isFloat = inputAudioFormat.encoding == C.ENCODING_PCM_FLOAT
        val frameBytes = 2 * if (isFloat) 4 else 2

        val inGain = preset.inputGain
        val decay = preset.decayGain
        val center = preset.centerBlend
        val endGain = preset.endGain
        val alpha = bassAlpha
        val dInt = delayInt
        val dFrac = delayFrac
        val dInv = 1f - dFrac

        while (inputBuffer.remaining() >= frameBytes) {
            var dryL = if (isFloat) inputBuffer.float else inputBuffer.short / PCM16_SCALE
            var dryR = if (isFloat) inputBuffer.float else inputBuffer.short / PCM16_SCALE
            if (!dryL.isFinite()) dryL = 0f
            if (!dryR.isFinite()) dryR = 0f

            // Split bass (< ~180 Hz) into mono bypass so XTC never weakens woofer punch.
            lpL += alpha * (dryL - lpL)
            lpR += alpha * (dryR - lpR)
            val monoBass = (lpL + lpR) * 0.5f
            val hpL = dryL - lpL
            val hpR = dryR - lpR

            // Fractional-sample delayed feedback lookup (from MeteorStudioASU/lcc).
            val idx0 = (writePos - dInt) and RING_MASK
            val idx1 = (writePos - dInt - 1) and RING_MASK
            val delL = ringL[idx0] * dInv + ringL[idx1] * dFrac
            val delR = ringR[idx0] * dInv + ringR[idx1] * dFrac

            val inL = hpL * inGain
            val inR = hpR * inGain
            var rawL = inL - decay * delR
            var rawR = inR - decay * delL
            if (!rawL.isFinite()) rawL = 0f
            if (!rawR.isFinite()) rawR = 0f

            ringL[writePos] = rawL
            ringR[writePos] = rawR
            writePos = (writePos + 1) and RING_MASK

            val mid = (inL + inR) * 0.5f * center
            val outL = monoBass + (rawL + mid) * endGain
            val outR = monoBass + (rawR + mid) * endGain

            val peak = max(abs(outL), abs(outR))
            val limGain = limiter.gainFor(peak)
            val finalL = (outL * limGain).coerceIn(-1f, 1f)
            val finalR = (outR * limGain).coerceIn(-1f, 1f)

            if (isFloat) {
                outputBuffer.putFloat(finalL)
                outputBuffer.putFloat(finalR)
            } else {
                outputBuffer.putShort(
                    (finalL * PCM16_SCALE).toInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                        .toShort()
                )
                outputBuffer.putShort(
                    (finalR * PCM16_SCALE).toInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                        .toShort()
                )
            }
        }

        if (inputBuffer.hasRemaining()) {
            outputBuffer.put(inputBuffer)
        }
        outputBuffer.flip()
    }

    override fun onFlush() {
        resetState()
    }

    override fun onReset() {
        resetState()
        configuredSampleRate = 0
        configuredDelayUs = 0f
    }

    private fun resetState() {
        lpL = 0f
        lpR = 0f
        ringL.fill(0f)
        ringR.fill(0f)
        writePos = 0
        limiter.reset()
    }

    private fun configureFor(sampleRate: Int, delayUs: Float) {
        val rate = if (sampleRate > 0) sampleRate else DEFAULT_SAMPLE_RATE
        if (rate != configuredSampleRate) {
            val omega = (2.0 * PI * BASS_CROSSOVER_HZ / rate).toFloat()
            bassAlpha = (omega / (1f + omega)).coerceIn(0f, 1f)
            limiter.configure(rate)
            configuredSampleRate = rate
            configuredDelayUs = 0f
        }
        if (delayUs != configuredDelayUs) {
            val delaySamples = delayUs * 1e-6f * rate
            val intPart = floor(delaySamples).toInt().coerceIn(1, RING_MASK - 2)
            delayInt = intPart
            delayFrac = (delaySamples - intPart).coerceIn(0f, 1f)
            configuredDelayUs = delayUs
        }
    }

    private companion object {
        const val PCM16_SCALE = 32768f
        const val DEFAULT_SAMPLE_RATE = 48000
        const val RING_SIZE = 64
        const val RING_MASK = RING_SIZE - 1
        const val BASS_CROSSOVER_HZ = 180.0

        // Gentle near-field / TV-room imaging (+4.6 dB max side lift, 0 dB mono dialogue).
        val SUBTLE = Preset(
            inputGain = 0.70f,
            decayGain = 0.42f,
            centerBlend = 0.30f,
            delayUs = 28f
        )

        // Deeper wrap-around LCC crosstalk cancellation (+6.8 dB max side lift, 0 dB mono dialogue).
        val WIDE = Preset(
            inputGain = 0.62f,
            decayGain = 0.58f,
            centerBlend = 0.45f,
            delayUs = 32f
        )

        fun presetFor(mode: SpatialAudioMode): Preset? = when (mode) {
            SpatialAudioMode.OFF -> null
            SpatialAudioMode.SUBTLE -> SUBTLE
            SpatialAudioMode.WIDE -> WIDE
        }
    }
}
