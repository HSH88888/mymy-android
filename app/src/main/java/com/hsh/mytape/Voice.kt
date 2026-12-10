package com.hsh.mytape

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import java.util.Locale

/**
 * 마이크 한 번 → 말한 곡 이름.
 * 폰 안의 음성 인식기(SpeechRecognizer)를 그대로 쓰고, 인식기가 없는 폰이면
 * 안드로이드 기본 '말로 검색' 화면을 부른다.
 */
class VoiceSearch(
    private val activity: Activity,
    private val onText: (String) -> Unit,
    private val onState: (listening: Boolean) -> Unit,
    private val onError: (String) -> Unit,
) {
    private var recognizer: SpeechRecognizer? = null
    private var running = false

    val available: Boolean get() = SpeechRecognizer.isRecognitionAvailable(activity)

    fun start() {
        if (running) return
        if (!available) {
            fallbackIntent()
            return
        }
        stop()
        val r = SpeechRecognizer.createSpeechRecognizer(activity)
        recognizer = r
        r.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                running = true
                onState(true)
            }

            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}

            override fun onError(error: Int) {
                running = false
                onState(false)
                onError(
                    when (error) {
                        SpeechRecognizer.ERROR_NO_MATCH,
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "다시 한 번 말해 주세요"
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "마이크 권한이 필요해요"
                        SpeechRecognizer.ERROR_NETWORK,
                        SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "인터넷에 연결되어 있지 않아요"
                        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "잠시 뒤에 다시 눌러 주세요"
                        else -> "목소리를 듣지 못했어요"
                    }
                )
                release()
            }

            override fun onResults(results: Bundle?) {
                running = false
                onState(false)
                val list = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val text = list?.firstOrNull()?.trim().orEmpty()
                if (text.isNotEmpty()) onText(text) else onError("다시 한 번 말해 주세요")
                release()
            }

            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ko-KR")
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
            putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, activity.packageName)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 1200)
        }
        try {
            running = true
            onState(true)
            r.startListening(intent)
        } catch (e: Exception) {
            running = false
            onState(false)
            onError("음성 인식을 시작하지 못했어요")
            release()
        }
    }

    /** 인식기가 없는 폰 — 안드로이드 '말로 검색' 화면에 맡긴다 */
    fun fallbackIntent(): Intent {
        return Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ko-KR")
            putExtra(RecognizerIntent.EXTRA_PROMPT, "듣고 싶은 곡 이름을 말해 주세요")
        }
    }

    fun listen(locale: Locale = Locale.KOREA) = start()

    fun stop() {
        try {
            recognizer?.stopListening()
        } catch (e: Exception) {
        }
        release()
        if (running) {
            running = false
            onState(false)
        }
    }

    private fun release() {
        try {
            recognizer?.cancel()
        } catch (e: Exception) {
        }
        try {
            recognizer?.destroy()
        } catch (e: Exception) {
        }
        recognizer = null
    }

    fun destroy() {
        stop()
    }
}
