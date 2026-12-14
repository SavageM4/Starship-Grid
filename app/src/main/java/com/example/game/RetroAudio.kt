package com.example.game

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.tanh
import kotlin.random.Random

/**
 * Heavy, punchy tactical sci-fi synthesizer (44.1kHz) using sub-bass punch sweeps,
 * saturated transients, filtered blast noise, and electric crackle — avoiding harsh 8-bit buzz
 * while giving every weapon weight and impact.
 */
class RetroAudio {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val muted = AtomicBoolean(false)
    private val activeTracks = AtomicInteger(0)
    private val maxConcurrentTracks = 8
    private val sampleRate = 44100
    private var lastShotTimeMs = 0L
    private var lastFighterShotTimeMs = 0L
    private var lastExplosionTimeMs = 0L
    private var lastMineDetonateTimeMs = 0L
    private var lastCollectTimeMs = 0L

    fun setMuted(isMuted: Boolean) {
        muted.set(isMuted)
    }

    fun release() {
        scope.cancel()
    }

    fun playUiClick() {
        playSmoothTone(
            startHz = 340f,
            endHz = 430f,
            durationMs = 30,
            volume = 0.09f,
            harmonicMix = 0.14f,
            attackMs = 3f
        )
    }

    fun playBuild() {
        playLayeredLock(
            lowStartHz = 130f,
            lowEndHz = 215f,
            highHz = 460f,
            durationMs = 115,
            volume = 0.17f
        )
    }

    fun playCraft() {
        playWarmChord(
            freq1 = 294f,
            freq2 = 440f,
            freq3 = 587f,
            durationMs = 220,
            volume = 0.15f
        )
    }

    fun playUpgrade() {
        playSmoothTone(
            startHz = 240f,
            endHz = 510f,
            durationMs = 130,
            volume = 0.15f,
            harmonicMix = 0.20f,
            attackMs = 5f
        )
    }

    fun playSalvage() {
        playSmoothTone(
            startHz = 360f,
            endHz = 165f,
            durationMs = 100,
            volume = 0.13f,
            harmonicMix = 0.12f,
            attackMs = 4f
        )
    }

    fun playCollectScrap() {
        val now = System.currentTimeMillis()
        if (now - lastCollectTimeMs < 70L) return
        lastCollectTimeMs = now
        playSmoothTone(
            startHz = 420f,
            endHz = 640f,
            durationMs = 75,
            volume = 0.10f,
            harmonicMix = 0.16f,
            attackMs = 4f
        )
    }

    fun playStanceChange() {
        playSmoothTone(
            startHz = 450f,
            endHz = 590f,
            durationMs = 55,
            volume = 0.10f,
            harmonicMix = 0.12f,
            attackMs = 4f
        )
    }

    fun playAlienAlert() {
        playDetunedShimmer(
            startHz = 480f,
            endHz = 340f,
            detuneHz = 15f,
            durationMs = 310,
            volume = 0.15f
        )
    }

    fun playSwarmAlert() {
        playDetunedShimmer(
            startHz = 290f,
            endHz = 150f,
            detuneHz = 24f,
            durationMs = 420,
            volume = 0.22f
        )
    }

    fun playFighterShoot() {
        val now = System.currentTimeMillis()
        if (now - lastFighterShotTimeMs < 85L) return
        lastFighterShotTimeMs = now
        playSmoothTone(
            startHz = 590f,
            endHz = 215f,
            durationMs = 46,
            volume = 0.11f,
            harmonicMix = 0.22f,
            attackMs = 2f
        )
    }

    fun playShoot(type: WeaponType) {
        val now = System.currentTimeMillis()
        val throttleMs = when (type) {
            WeaponType.GATLING_GUN -> 65L
            WeaponType.PULSE_TURRET -> 75L
            else -> 55L
        }
        if (now - lastShotTimeMs < throttleMs) return
        lastShotTimeMs = now

        when (type) {
            // Punchy heavy-caliber autocannon thump with mechanical snap
            WeaponType.PULSE_TURRET -> playPunchyBlast(
                subStartHz = 195f,
                subEndHz = 54f,
                bodyStartHz = 420f,
                bodyEndHz = 110f,
                noiseCutoff = 0.26f,
                noiseMix = 0.45f,
                drive = 1.8f,
                durationMs = 78,
                volume = 0.18f
            )

            // Electric lightning crackle + thunder snap
            WeaponType.STASIS_TURRET -> playLightningSnap(
                durationMs = 165,
                volume = 0.18f
            )

            // Pneumatic heavy mine-tube launch thump
            WeaponType.MINE_LAUNCHER -> playPunchyBlast(
                subStartHz = 145f,
                subEndHz = 48f,
                bodyStartHz = 260f,
                bodyEndHz = 92f,
                noiseCutoff = 0.14f,
                noiseMix = 0.38f,
                drive = 1.4f,
                durationMs = 115,
                volume = 0.16f
            )

            // Deep booming long-range artillery cannon blast
            WeaponType.FLAK_CANNON -> playPunchyBlast(
                subStartHz = 140f,
                subEndHz = 36f,
                bodyStartHz = 310f,
                bodyEndHz = 68f,
                noiseCutoff = 0.19f,
                noiseMix = 0.62f,
                drive = 2.4f,
                durationMs = 165,
                volume = 0.24f
            )

            // Tight rapid rotary mechanical bark
            WeaponType.GATLING_GUN -> playPunchyBlast(
                subStartHz = 230f,
                subEndHz = 72f,
                bodyStartHz = 540f,
                bodyEndHz = 165f,
                noiseCutoff = 0.34f,
                noiseMix = 0.48f,
                drive = 1.9f,
                durationMs = 52,
                volume = 0.14f
            )

            // Hyper-velocity electromagnetic crack + sub-bass shockwave
            WeaponType.RAIL_CANNON -> playRailDischarge(
                durationMs = 240,
                volume = 0.26f
            )
        }
    }

    fun playMineDetonate() {
        val now = System.currentTimeMillis()
        if (now - lastMineDetonateTimeMs < 65L) return
        lastMineDetonateTimeMs = now
        playPunchyBlast(
            subStartHz = 135f,
            subEndHz = 32f,
            bodyStartHz = 280f,
            bodyEndHz = 58f,
            noiseCutoff = 0.16f,
            noiseMix = 0.72f,
            drive = 2.5f,
            durationMs = 210,
            volume = 0.24f
        )
    }

    fun playExplosion() {
        val now = System.currentTimeMillis()
        if (now - lastExplosionTimeMs < 65L) return
        lastExplosionTimeMs = now
        playPunchyBlast(
            subStartHz = 120f,
            subEndHz = 30f,
            bodyStartHz = 220f,
            bodyEndHz = 52f,
            noiseCutoff = 0.13f,
            noiseMix = 0.74f,
            drive = 2.2f,
            durationMs = 195,
            volume = 0.21f
        )
    }

    fun playHullHit() {
        playPunchyBlast(
            subStartHz = 110f,
            subEndHz = 34f,
            bodyStartHz = 190f,
            bodyEndHz = 55f,
            noiseCutoff = 0.10f,
            noiseMix = 0.55f,
            drive = 2.1f,
            durationMs = 210,
            volume = 0.23f
        )
    }

    fun playWaveStart() {
        playWarmChord(
            freq1 = 165f,
            freq2 = 247f,
            freq3 = 330f,
            durationMs = 270,
            volume = 0.17f
        )
    }

    fun playBarrage() {
        playRailDischarge(
            durationMs = 340,
            volume = 0.26f
        )
    }

    private fun playPunchyBlast(
        subStartHz: Float,
        subEndHz: Float,
        bodyStartHz: Float,
        bodyEndHz: Float,
        noiseCutoff: Float,
        noiseMix: Float,
        drive: Float,
        durationMs: Int,
        volume: Float
    ) {
        if (muted.get()) return
        scope.launch {
            val count = (sampleRate * durationMs) / 1000
            if (count <= 0) return@launch
            val pcm = ShortArray(count)
            val attackSamples = (sampleRate * 0.002f).coerceAtLeast(1f)
            var subPhase = 0.0
            var bodyPhase = 0.0
            var lpNoise = 0f

            for (i in 0 until count) {
                val t = i.toFloat() / count
                val drop = 1f - (1f - t) * (1f - t) * (1f - t)
                val subHz = subStartHz + (subEndHz - subStartHz) * drop
                val bodyHz = bodyStartHz + (bodyEndHz - bodyStartHz) * drop
                subPhase += 2.0 * PI * subHz / sampleRate
                bodyPhase += 2.0 * PI * bodyHz / sampleRate

                val rawNoise = Random.nextFloat() * 2f - 1f
                lpNoise += noiseCutoff * (rawNoise - lpNoise)

                val attack = (i / attackSamples).coerceIn(0f, 1f)
                val punchEnv = attack * exp(-3.4f * t) * ((1f - t) * 7f).coerceIn(0f, 1f)
                val crackEnv = attack * exp(-14f * t)

                val tonal = sin(subPhase) * 0.65 + sin(bodyPhase) * 0.35 * exp(-5.0 * t)
                val mixed = tonal * (1f - noiseMix * 0.65f) + lpNoise * noiseMix * 1.45f + rawNoise * 0.25f * crackEnv
                val saturated = tanh(mixed * drive)

                pcm[i] = (saturated * volume * punchEnv * Short.MAX_VALUE).toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
            emitPcm(pcm)
        }
    }

    private fun playLightningSnap(durationMs: Int, volume: Float) {
        if (muted.get()) return
        scope.launch {
            val count = (sampleRate * durationMs) / 1000
            if (count <= 0) return@launch
            val pcm = ShortArray(count)
            val attackSamples = (sampleRate * 0.0015f).coerceAtLeast(1f)
            var subPhase = 0.0
            var arcPhase = 0.0
            var prevNoise = 0f
            var crackleHold = 0f
            var holdCounter = 0

            for (i in 0 until count) {
                val t = i.toFloat() / count
                val subHz = 175f - 125f * t
                val arcHz = 620f + 340f * sin(t * 48f)
                subPhase += 2.0 * PI * subHz / sampleRate
                arcPhase += 2.0 * PI * arcHz / sampleRate

                if (holdCounter <= 0) {
                    crackleHold = if (Random.nextFloat() < 0.35f) (Random.nextFloat() * 2f - 1f) else 0f
                    holdCounter = 18 + Random.nextInt(45)
                } else {
                    holdCounter--
                }
                val rawNoise = Random.nextFloat() * 2f - 1f
                val hpNoise = rawNoise - prevNoise * 0.72f
                prevNoise = rawNoise

                val attack = (i / attackSamples).coerceIn(0f, 1f)
                val env = attack * exp(-3.0f * t) * ((1f - t) * 7f).coerceIn(0f, 1f)
                val sample = sin(subPhase) * 0.45 + sin(arcPhase) * 0.22 * exp(-2.5 * t) +
                    hpNoise * 0.38f + crackleHold * 0.42f
                val saturated = tanh(sample * 1.9)

                pcm[i] = (saturated * volume * env * Short.MAX_VALUE).toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
            emitPcm(pcm)
        }
    }

    private fun playRailDischarge(durationMs: Int, volume: Float) {
        if (muted.get()) return
        scope.launch {
            val count = (sampleRate * durationMs) / 1000
            if (count <= 0) return@launch
            val pcm = ShortArray(count)
            val attackSamples = (sampleRate * 0.0015f).coerceAtLeast(1f)
            var subPhase = 0.0
            var railPhase = 0.0
            var lpNoise = 0f

            for (i in 0 until count) {
                val t = i.toFloat() / count
                val fastDrop = 1f - (1f - t) * (1f - t) * (1f - t) * (1f - t)
                val subHz = 160f - 122f * fastDrop
                val railHz = 980f - 840f * fastDrop
                subPhase += 2.0 * PI * subHz / sampleRate
                railPhase += 2.0 * PI * railHz / sampleRate

                val rawNoise = Random.nextFloat() * 2f - 1f
                lpNoise += 0.28f * (rawNoise - lpNoise)

                val attack = (i / attackSamples).coerceIn(0f, 1f)
                val env = attack * exp(-2.6f * t) * ((1f - t) * 6f).coerceIn(0f, 1f)
                val snap = exp(-18f * t) * rawNoise * 0.5f
                val mix = sin(subPhase) * 0.62 + sin(railPhase) * 0.36 * exp(-4.5 * t) + lpNoise * 0.42 + snap
                val saturated = tanh(mix * 2.5)

                pcm[i] = (saturated * volume * env * Short.MAX_VALUE).toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
            emitPcm(pcm)
        }
    }

    private fun playSmoothTone(
        startHz: Float,
        endHz: Float,
        durationMs: Int,
        volume: Float,
        harmonicMix: Float = 0.15f,
        attackMs: Float = 5f
    ) {
        if (muted.get()) return
        scope.launch {
            val count = (sampleRate * durationMs) / 1000
            if (count <= 0) return@launch
            val pcm = ShortArray(count)
            val attackSamples = ((sampleRate * attackMs) / 1000f).coerceAtLeast(1f)
            var phase = 0.0
            for (i in 0 until count) {
                val t = i.toFloat() / count
                val freq = startHz + (endHz - startHz) * t
                phase += 2.0 * PI * freq / sampleRate
                val attack = (i / attackSamples).coerceIn(0f, 1f)
                val decay = exp(-3.4f * t)
                val fadeOut = ((1f - t) * 8f).coerceIn(0f, 1f)
                val env = attack * decay * fadeOut
                val wave = sin(phase) * (1.0 - harmonicMix) + sin(phase * 2.0) * harmonicMix
                pcm[i] = (wave * volume * env * Short.MAX_VALUE).toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
            emitPcm(pcm)
        }
    }

    private fun playLayeredLock(
        lowStartHz: Float,
        lowEndHz: Float,
        highHz: Float,
        durationMs: Int,
        volume: Float
    ) {
        if (muted.get()) return
        scope.launch {
            val count = (sampleRate * durationMs) / 1000
            if (count <= 0) return@launch
            val pcm = ShortArray(count)
            val attackSamples = (sampleRate * 0.004f).coerceAtLeast(1f)
            var lowPhase = 0.0
            var highPhase = 0.0
            for (i in 0 until count) {
                val t = i.toFloat() / count
                val lowFreq = lowStartHz + (lowEndHz - lowStartHz) * t
                lowPhase += 2.0 * PI * lowFreq / sampleRate
                highPhase += 2.0 * PI * highHz / sampleRate
                val attack = (i / attackSamples).coerceIn(0f, 1f)
                val env = attack * exp(-3.2f * t) * ((1f - t) * 7f).coerceIn(0f, 1f)
                val chimeEnv = if (t > 0.24f) exp(-5.0f * (t - 0.24f)) else 0f
                val sample = sin(lowPhase) * 0.72 + sin(highPhase) * 0.35 * chimeEnv
                pcm[i] = (sample * volume * env * Short.MAX_VALUE).toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
            emitPcm(pcm)
        }
    }

    private fun playWarmChord(
        freq1: Float,
        freq2: Float,
        freq3: Float,
        durationMs: Int,
        volume: Float
    ) {
        if (muted.get()) return
        scope.launch {
            val count = (sampleRate * durationMs) / 1000
            if (count <= 0) return@launch
            val pcm = ShortArray(count)
            val attackSamples = (sampleRate * 0.012f).coerceAtLeast(1f)
            var p1 = 0.0
            var p2 = 0.0
            var p3 = 0.0
            for (i in 0 until count) {
                val t = i.toFloat() / count
                p1 += 2.0 * PI * freq1 / sampleRate
                p2 += 2.0 * PI * freq2 / sampleRate
                p3 += 2.0 * PI * freq3 / sampleRate
                val attack = (i / attackSamples).coerceIn(0f, 1f)
                val env = attack * exp(-2.8f * t) * ((1f - t) * 6f).coerceIn(0f, 1f)
                val s2 = if (t > 0.12f) sin(p2) * 0.40 else 0.0
                val s3 = if (t > 0.24f) sin(p3) * 0.32 else 0.0
                val mix = sin(p1) * 0.50 + s2 + s3
                pcm[i] = (mix * volume * env * Short.MAX_VALUE).toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
            emitPcm(pcm)
        }
    }

    private fun playDetunedShimmer(
        startHz: Float,
        endHz: Float,
        detuneHz: Float,
        durationMs: Int,
        volume: Float
    ) {
        if (muted.get()) return
        scope.launch {
            val count = (sampleRate * durationMs) / 1000
            if (count <= 0) return@launch
            val pcm = ShortArray(count)
            val attackSamples = (sampleRate * 0.018f).coerceAtLeast(1f)
            var p1 = 0.0
            var p2 = 0.0
            for (i in 0 until count) {
                val t = i.toFloat() / count
                val freq = startHz + (endHz - startHz) * t
                p1 += 2.0 * PI * freq / sampleRate
                p2 += 2.0 * PI * (freq + detuneHz) / sampleRate
                val attack = (i / attackSamples).coerceIn(0f, 1f)
                val env = attack * exp(-2.4f * t) * ((1f - t) * 5f).coerceIn(0f, 1f)
                val wave = (sin(p1) + sin(p2)) * 0.5
                pcm[i] = (wave * volume * env * Short.MAX_VALUE).toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
            emitPcm(pcm)
        }
    }

    private suspend fun emitPcm(pcm: ShortArray) {
        if (activeTracks.incrementAndGet() > maxConcurrentTracks) {
            activeTracks.decrementAndGet()
            return
        }
        var track: AudioTrack? = null
        try {
            val bufferBytes = pcm.size * 2
            track = AudioTrack.Builder()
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
                .setTransferMode(AudioTrack.MODE_STATIC)
                .setBufferSizeInBytes(bufferBytes)
                .build()
            track.write(pcm, 0, pcm.size)
            track.play()
            delay((pcm.size * 1000L) / sampleRate + 25L)
        } catch (_: Throwable) {
        } finally {
            try {
                track?.stop()
                track?.release()
            } catch (_: Throwable) {
            }
            activeTracks.decrementAndGet()
        }
    }
}
