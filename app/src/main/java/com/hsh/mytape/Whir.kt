package com.hsh.mytape

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.sin

/**
 * 뒤로 감기 소리 — 카세트 테이프가 빠르게 감기는 "위이잉".
 * 녹음된 소리가 아니라 앱이 직접 만든다: 모터 윙윙(낮은 음 + 배음, 살짝 떨림) + 테이프가 스치는 쉬익(걸러 낸 잡음).
 * 1초짜리를 끊김 없이 되풀이한다 (모든 음이 1초에 딱 맞게 돌아오는 주파수라 이음매가 없다).
 */
class Whir {
    private var track: AudioTrack? = null

    fun start() {
        if (track != null) return
        val t = try { build() } catch (e: Exception) { null } ?: return
        try {
            t.play()
            track = t
        } catch (e: Exception) {
            t.release()
        }
    }

    fun stop() {
        val t = track ?: return
        track = null
        try { t.stop() } catch (_: Exception) {}
        t.release()
    }

    private fun build(): AudioTrack {
        val rate = 22050
        val n = rate // 1초
        val pcm = ShortArray(n)
        var seed = 0x2545F491L
        var lp = 0.0
        var lp2 = 0.0
        // 잡음은 끝과 처음이 이어지게 앞뒤를 살짝 겹쳐 섞는다
        val noise = DoubleArray(n)
        for (i in 0 until n) {
            seed = seed * 6364136223846793005L + 1442695040888963407L
            val r = ((seed ushr 33).toDouble() / 2147483648.0) * 2.0 - 1.0
            lp += 0.18 * (r - lp)          // 높은 쉬익만 남기는 거름
            lp2 += 0.035 * (r - lp2)       // 낮은 웅웅
            noise[i] = (lp - lp2) * 0.9 + lp2 * 0.5
        }
        val fade = rate / 20
        for (i in 0 until fade) {
            val a = i.toDouble() / fade
            noise[i] = noise[i] * a + noise[n - fade + i] * (1 - a)
        }
        for (i in 0 until n) {
            val s = i.toDouble() / rate
            val wob = 1.0 + 0.004 * sin(2 * PI * 7 * s)           // 모터 떨림 (1초에 7번)
            val motor = 0.30 * sin(2 * PI * 610 * s * wob) +
                0.16 * sin(2 * PI * 1220 * s * wob) +
                0.07 * sin(2 * PI * 1830 * s * wob)
            val flutter = 0.85 + 0.15 * sin(2 * PI * 13 * s)      // 릴이 도는 결
            val v = (motor * flutter + noise[i] * 0.55) * 0.42
            pcm[i] = (v.coerceIn(-1.0, 1.0) * 32767).toInt().toShort()
        }
        val t = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build(),
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(rate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build(),
            )
            .setTransferMode(AudioTrack.MODE_STATIC)
            .setBufferSizeInBytes(n * 2)
            .build()
        t.write(pcm, 0, n)
        t.setLoopPoints(0, n, -1)
        t.setVolume(0.55f)
        return t
    }
}
